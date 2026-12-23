package immersivelibrary.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

import immersivelibrary.LibraryConfig;
import immersivelibrary.api.FogApi;
import immersivelibrary.api.FogFace;
import immersivelibrary.api.FogFaces;
import immersivelibrary.fog.FogStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumSkyBlock;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Puts the declared face sprites (api.FogFaces) on the block atlas, places faces and keeps the list of those out.
 * Costs nothing while no face is out.
 */
@SideOnly(Side.CLIENT)
public final class FogFaceEvents
{
	/** A place for a face: tries a tick, and the sky light that counts as open air (under the sky or trees). */
	private static final int TRIES = 4, OPEN_SKY = 12;
	private static final Random RAND = new Random();
	private static final Map<String, TextureAtlasSprite> SPRITES = new HashMap<>();
	private static final List<FogFaceParticle> OUT = new ArrayList<>();

	/** The face's fog now, 0-1: its own, or the library's mixed fog (none while the player has turned that fog off). */
	static float thickness(FogFace face)
	{
		if (face.strength() != null)
		{
			return face.strength().now();
		}
		FogStack stack = FogApi.clientStack();
		if (!LibraryConfig.FOG.enabled || stack.isEmpty())
		{
			return 0.0F;
		}
		FogStack.Mix mix = stack.mix(1.0F);
		return mix == null ? 0.0F : mix.strongest();
	}

	public static boolean spawn(FogFace face, double[] at)
	{
		Minecraft mc = Minecraft.getMinecraft();
		WorldClient world = mc.world;
		Entity view = mc.getRenderViewEntity();
		prune();
		if (world == null || view == null || OUT.size() >= FogFaces.MAX_FACES || thickness(face) <= 0.0F)
		{
			return false;
		}
		TextureAtlasSprite sprite = pickSprite(face);
		if (sprite == null)
		{
			return false;
		}
		Vec3d place = at != null ? new Vec3d(at[0], at[1], at[2]) : edgeOfSight(world, view, face);
		if (place == null)
		{
			return false;
		}
		FogFaceParticle particle = new FogFaceParticle(world, place.x, place.y, place.z, face, sprite);
		mc.effectRenderer.addEffect(particle);
		OUT.add(particle);
		return true;
	}

	public static int count(String owner)
	{
		prune();
		int n = 0;
		for (FogFaceParticle p : OUT)
		{
			if (p.owner().equals(owner))
			{
				n++;
			}
		}
		return n;
	}

	public static void clear(String owner)
	{
		Iterator<FogFaceParticle> it = OUT.iterator();
		while (it.hasNext())
		{
			FogFaceParticle p = it.next();
			if (p.owner().equals(owner))
			{
				p.setExpired();
				it.remove();
			}
		}
	}

	/*
	 * Forge fires this for every atlas, and some mods stitch atlases of their own. Faces are drawn on the block atlas
	 * (FogFaceParticle's layer), so only that one counts: sprites from another would be drawn with the wrong part of the
	 * block atlas.
	 */
	@SubscribeEvent
	public void onTextureStitch(TextureStitchEvent.Pre event)
	{
		TextureMap map = event.getMap();
		if (map != Minecraft.getMinecraft().getTextureMapBlocks())
		{
			return;
		}
		SPRITES.clear();
		for (String name : FogFaces.declaredSprites())
		{
			SPRITES.put(name, map.registerSprite(new ResourceLocation(name)));
		}
	}

	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event)
	{
		if (event.getWorld().isRemote)
		{
			OUT.clear();
		}
	}

	private static void prune()
	{
		OUT.removeIf(p -> !p.isAlive());
	}

	private static TextureAtlasSprite pickSprite(FogFace face)
	{
		List<TextureAtlasSprite> ready = new ArrayList<>();
		for (String name : face.sprites())
		{
			TextureAtlasSprite sprite = SPRITES.get(name);
			if (sprite != null)
			{
				ready.add(sprite);
			}
		}
		return ready.isEmpty() ? null : ready.get(RAND.nextInt(ready.size()));
	}

	/** Some way off, to one side of where the viewer looks, out in the open with a clear line from the eyes; null if no place. */
	private static Vec3d edgeOfSight(WorldClient world, Entity view, FogFace face)
	{
		Vec3d eye = view.getPositionEyes(1.0F);
		for (int i = 0; i < TRIES; i++)
		{
			float side = (face.sideMin() + RAND.nextFloat() * (face.sideMax() - face.sideMin())) * (RAND.nextBoolean() ? 1.0F : -1.0F);
			float yaw = (view.rotationYaw + side) * (float) Math.PI / 180.0F;
			double out = face.placeNear() + RAND.nextDouble() * (face.placeFar() - face.placeNear());
			/* Where the viewer looks at this yaw: -sin across, cos along (Entity.getLook). */
			Vec3d at = new Vec3d(eye.x - MathHelper.sin(yaw) * out, eye.y + face.low() + RAND.nextDouble() * (face.high() - face.low()), eye.z + MathHelper.cos(yaw) * out);
			BlockPos pos = new BlockPos(at);
			if (!world.isBlockLoaded(pos) || !world.isAirBlock(pos) || world.getLightFor(EnumSkyBlock.SKY, pos) < OPEN_SKY)
			{
				continue;
			}
			if (world.rayTraceBlocks(eye, at, false, true, false) != null)
			{
				continue;
			}
			return at;
		}
		return null;
	}
}
