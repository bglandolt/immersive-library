package immersivelibrary.client;

import org.lwjgl.opengl.GL11;

import immersivelibrary.LibraryConfig;
import immersivelibrary.api.Fog;
import immersivelibrary.api.FogApi;
import immersivelibrary.fog.FogMath;
import immersivelibrary.fog.FogStack;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Draws the fogs in {@link FogApi}'s client stack, with Forge's fog events only.
 *
 * <ul>
 * <li>Colour (FogColors): turned toward the mixed colour, dimmed with the daylight.</li>
 * <li>Distance (RenderFogEvent): Forge fires it only in open air (not under water, in lava or while blind), after
 * vanilla has set its linear fog. We read the start and end just set, so a dimension's thick fog or a boss's is our
 * base, and only ever bring them nearer.</li>
 * </ul>
 * Runs last (LOWEST), so another mod's fog colour is the base we turn from rather than something we cover.
 */
@SideOnly(Side.CLIENT)
public final class FogEvents
{
	/** A fog message from the server, on the network thread: handed to the main thread. */
	public static void handle(final String source, final Fog fog, final int releaseTicks)
	{
		Minecraft.getMinecraft().addScheduledTask(() ->
		{
			if (fog != null)
			{
				FogApi.request(source, fog);
			}
			else
			{
				FogApi.release(source, releaseTicks);
			}
		});
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END)
		{
			return;
		}
		FogStack stack = FogApi.clientStack();
		if (Minecraft.getMinecraft().world == null)
		{
			stack.clear();
		}
		else if (!stack.isEmpty())
		{
			stack.tick();
		}
	}

	@SubscribeEvent
	public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event)
	{
		// Network thread: the clear runs on the main thread.
		Minecraft.getMinecraft().addScheduledTask(() -> FogApi.clientStack().clear());
	}

	/*
	 * Changing dimension swaps the client's world without ever leaving it empty, so the tick above never clears. A fog
	 * belongs to the world it was asked for in (a horde, a haunting): it goes with that world, as the library's faces and
	 * poses do. A mod that wants its fog in the new dimension asks again (on the server, from PlayerChangedDimensionEvent:
	 * that message comes after the dimension change).
	 */
	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event)
	{
		if (event.getWorld().isRemote)
		{
			FogApi.clientStack().clear();
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onFogColours(EntityViewRenderEvent.FogColors event)
	{
		FogStack.Mix mix = mixFor(event, (float) event.getRenderPartialTicks());
		if (mix == null || mix.colourAmount <= 0.0F)
		{
			return;
		}
		float partial = (float) event.getRenderPartialTicks();
		float light = Minecraft.getMinecraft().world.getSunBrightness(partial);
		event.setRed(FogMath.channel(event.getRed(), mix.red, light, mix.colourAmount));
		event.setGreen(FogMath.channel(event.getGreen(), mix.green, light, mix.colourAmount));
		event.setBlue(FogMath.channel(event.getBlue(), mix.blue, light, mix.colourAmount));
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onRenderFog(EntityViewRenderEvent.RenderFogEvent event)
	{
		FogStack.Mix mix = mixFor(event, (float) event.getRenderPartialTicks());
		if (mix == null || mix.thickness <= 0.0F)
		{
			return;
		}
		float baseStart = GL11.glGetFloat(GL11.GL_FOG_START);
		float baseEnd = GL11.glGetFloat(GL11.GL_FOG_END);
		if (!(baseEnd > 0.0F))
		{
			baseEnd = event.getFarPlaneDistance();
			baseStart = event.getFogMode() == -1 ? 0.0F : baseEnd * 0.75F;
		}
		float[] range = FogMath.range(baseStart, baseEnd, mix.thickness);
		GlStateManager.setFogStart(range[0]);
		GlStateManager.setFogEnd(range[1]);
	}

	/** The mixed fog, or null when it is off, nothing shows, or the camera is not in open air or is blind. */
	private static FogStack.Mix mixFor(EntityViewRenderEvent event, float partial)
	{
		if (!LibraryConfig.FOG.enabled || FogApi.clientStack().isEmpty() || Minecraft.getMinecraft().world == null)
		{
			return null;
		}
		if (event.getState() == null || event.getState().getMaterial() != Material.AIR)
		{
			return null;
		}
		Entity viewer = event.getEntity();
		if (viewer instanceof EntityLivingBase && ((EntityLivingBase) viewer).isPotionActive(MobEffects.BLINDNESS))
		{
			return null;
		}
		return FogApi.clientStack().mix(partial);
	}
}
