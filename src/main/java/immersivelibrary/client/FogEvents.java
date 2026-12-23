package immersivelibrary.client;

import java.lang.reflect.Field;

import org.lwjgl.opengl.GL11;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.LibraryConfig;
import immersivelibrary.api.Fog;
import immersivelibrary.api.FogApi;
import immersivelibrary.fog.FogMath;
import immersivelibrary.fog.FogStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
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
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Draws the fogs in {@link FogApi}'s client stack, with Forge's fog events only.
 *
 * <ul>
 * <li>Colour (FogColors): turned toward the mixed colour, dimmed with the daylight, then any tints.</li>
 * <li>Distance, linear (RenderFogEvent): Forge fires it only in open air (not under water, in lava or while blind), after
 * vanilla has set its linear fog. We read the start and end just set, so a dimension's thick fog or a boss's is our
 * base, and only ever bring them nearer.</li>
 * <li>Distance, exponential (FogDensity): once an exponential fog is past the halfway of its ramp, we take the fog over
 * there (cancelling the event sets EXP2 and the density; Forge then skips vanilla's own fog and RenderFogEvent, see
 * EntityRenderer.setupFog). Every other fog, linear ones included, is folded into that density.</li>
 * <li>Another mod that cancels FogDensity itself (as ToroQuest's haunting did before it asked here) would otherwise
 * drop every linear fog of ours, since RenderFogEvent then never fires: we listen to the cancelled event too, and fold
 * ours into whatever it set, only ever thicker.</li>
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
		if (mix == null || (mix.colourAmount <= 0.0F && mix.tintAmount <= 0.0F))
		{
			return;
		}
		float partial = (float) event.getRenderPartialTicks();
		if (mix.colourAmount > 0.0F)
		{
			/* A world with no sky (the Nether) has no day and night; its sun brightness is stuck at midnight, so its fog isn't dimmed. */
			net.minecraft.client.multiplayer.WorldClient world = Minecraft.getMinecraft().world;
			float light = world.provider.hasSkyLight() ? FogMath.light(world.getSunBrightness(partial), mix.nightShare) : 1.0F;
			event.setRed(FogMath.channel(event.getRed(), mix.red, light, mix.colourAmount));
			event.setGreen(FogMath.channel(event.getGreen(), mix.green, light, mix.colourAmount));
			event.setBlue(FogMath.channel(event.getBlue(), mix.blue, light, mix.colourAmount));
		}
		if (mix.tintAmount > 0.0F)
		{
			float[] rgb = { event.getRed(), event.getGreen(), event.getBlue() };
			FogMath.tint(rgb, mix.tintRed, mix.tintGreen, mix.tintBlue, mix.tintAmount);
			event.setRed(rgb[0]);
			event.setGreen(rgb[1]);
			event.setBlue(rgb[2]);
		}
	}

	/*
	 * Exponential fog past halfway: the fog is ours, drawn here (vanilla and RenderFogEvent are skipped once this is
	 * cancelled). A fog another mod has already taken over (cancelled) is thickened by ours, never thinned.
	 */
	@SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
	public void onFogDensity(EntityViewRenderEvent.FogDensity event)
	{
		FogStack.Mix mix = mixFor(event, (float) event.getRenderPartialTicks());
		if (mix == null || (mix.thickness <= 0.0F && !mix.hasExponential()))
		{
			return;
		}
		if (event.isCanceled())
		{
			foldIntoTaken(event, mix);
			return;
		}
		if (!mix.exponentialPastHalfway())
		{
			return; // linear: RenderFogEvent draws it, on vanilla's own start and end
		}
		float[] base = vanillaBase();
		FogMath.Shape shape = FogMath.shape(base[0], base[1], mix.thickness, mix.exponentialRamps, mix.exponentialThickest);
		if (!shape.exponential)
		{
			return;
		}
		GlStateManager.setFog(GlStateManager.FogMode.EXP2);
		GlStateManager.setFogStart(0.0F);
		GlStateManager.setFogEnd(shape.end);
		event.setDensity(shape.density);
		event.setCanceled(true);
	}

	/* Another mod set the fog itself this frame: ours on top of what it set, in its mode, only ever thicker. */
	private static void foldIntoTaken(EntityViewRenderEvent.FogDensity event, FogStack.Mix mix)
	{
		int mode = GL11.glGetInteger(GL11.GL_FOG_MODE);
		if (mode == GL11.GL_LINEAR)
		{
			float baseStart = GL11.glGetFloat(GL11.GL_FOG_START);
			float baseEnd = GL11.glGetFloat(GL11.GL_FOG_END);
			if (!(baseEnd > 0.0F))
			{
				return;
			}
			FogMath.Shape shape = FogMath.shape(baseStart, baseEnd, mix.thickness, mix.exponentialRamps, mix.exponentialThickest);
			if (shape.exponential)
			{
				GlStateManager.setFog(GlStateManager.FogMode.EXP2);
				GlStateManager.setFogStart(0.0F);
				GlStateManager.setFogEnd(shape.end);
				event.setDensity(shape.density);
			}
			else
			{
				GlStateManager.setFogStart(shape.start);
				GlStateManager.setFogEnd(shape.end);
			}
		}
		else if (mode == GL11.GL_EXP2)
		{
			float[] base = vanillaBase();
			FogMath.Shape shape = FogMath.shape(base[0], base[1], mix.thickness, mix.exponentialRamps, mix.exponentialThickest);
			float ours = shape.exponential ? shape.density : shape.end < base[1] ? FogMath.EXP2_GONE / Math.max(1.0F, shape.end) : 0.0F;
			if (ours > event.getDensity())
			{
				event.setDensity(ours);
				GlStateManager.setFogEnd(FogMath.EXP2_GONE / ours);
			}
		}
		// GL_EXP is water's kind of fog; another mod's use of it is left alone.
	}

	/* The linear fog vanilla would set in open air: {start, end}. Its far plane is the view distance in blocks. */
	private static float[] vanillaBase()
	{
		Minecraft mc = Minecraft.getMinecraft();
		float far = mc.gameSettings.renderDistanceChunks * 16.0F;
		Entity view = mc.getRenderViewEntity();
		boolean thick = false;
		if (mc.world != null && view != null)
		{
			thick = mc.world.provider.doesXZShowFog((int) view.posX, (int) view.posZ) || mc.ingameGUI.getBossOverlay().shouldCreateFog();
		}
		return thick ? new float[] { far * 0.05F, Math.min(far, 192.0F) * 0.5F } : new float[] { far * 0.75F, far };
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onRenderFog(EntityViewRenderEvent.RenderFogEvent event)
	{
		FogStack.Mix mix = mixFor(event, (float) event.getRenderPartialTicks());
		if (mix == null || (mix.thickness <= 0.0F && !mix.hasExponential()))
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
		if (!mix.hasExponential())
		{
			// Exactly as before exponential fog was added.
			float[] range = FogMath.range(baseStart, baseEnd, mix.thickness);
			GlStateManager.setFogStart(range[0]);
			GlStateManager.setFogEnd(range[1]);
			return;
		}
		// An exponential fog still in its linear half (past halfway, FogDensity has drawn it and this never fires).
		FogMath.Shape shape = FogMath.shape(baseStart, baseEnd, mix.thickness, mix.exponentialRamps, mix.exponentialThickest);
		if (!shape.exponential)
		{
			GlStateManager.setFogStart(shape.start);
			GlStateManager.setFogEnd(shape.end);
		}
	}

	// ---------------------------------------------------------------- the final colour

	private static Field fogRed;
	private static Field fogGreen;
	private static Field fogBlue;
	private static boolean fieldsTried;

	/**
	 * The fog colour this frame once every mod's tint has had its turn, ours included, as {r, g, b} 0-1: the
	 * renderer's own, read after FogColors, for a sky or particles drawn to match the fog. Null when it can't be read.
	 */
	public static float[] finalColour()
	{
		EntityRenderer renderer = Minecraft.getMinecraft().entityRenderer;
		if (renderer == null || !fields())
		{
			return null;
		}
		try
		{
			return new float[] { fogRed.getFloat(renderer), fogGreen.getFloat(renderer), fogBlue.getFloat(renderer) };
		}
		catch (IllegalAccessException | RuntimeException e)
		{
			return null;
		}
	}

	private static boolean fields()
	{
		if (!fieldsTried)
		{
			fieldsTried = true;
			try
			{
				fogRed = ReflectionHelper.findField(EntityRenderer.class, "fogColorRed", "field_175080_Q");
				fogGreen = ReflectionHelper.findField(EntityRenderer.class, "fogColorGreen", "field_175082_R");
				fogBlue = ReflectionHelper.findField(EntityRenderer.class, "fogColorBlue", "field_175081_S");
			}
			catch (RuntimeException e)
			{
				fogRed = null;
				ImmersiveLibrary.LOG.warn("The fog's final colour can't be read: {}", e.toString());
			}
		}
		return fogRed != null && fogGreen != null && fogBlue != null;
	}

	/** The mixed fog, or null when it is off, nothing shows, or the camera is under water, in lava, or blind. */
	private static FogStack.Mix mixFor(EntityViewRenderEvent event, float partial)
	{
		if (!LibraryConfig.FOG.enabled || FogApi.clientStack().isEmpty() || Minecraft.getMinecraft().world == null)
		{
			return null;
		}
		/* Vanilla draws its own fog under water and in lava and leaves it alone everywhere else, a ladder, vines or a doorway included. */
		if (event.getState() == null || event.getState().getMaterial().isLiquid())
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
