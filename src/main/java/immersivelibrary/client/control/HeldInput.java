package immersivelibrary.client.control;

import immersivelibrary.api.CrowdControl;
import immersivelibrary.client.input.ClickClaims;
import immersivelibrary.net.HoldMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.MovementInput;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The client's side of crowd control: the local player held (api.CrowdControl) can't walk, jump or sneak, and their
 * attack and use clicks, item keys and mouse wheel do nothing. As a hold starts their hands let go and an open
 * inventory or container closes. Looking around, chat and the pause menu stay free.
 */
@SideOnly(Side.CLIENT)
public final class HeldInput
{
	/** The click claimant's id, in the log. */
	public static final String CLAIMANT = "immersivelibrary:held";

	private HeldInput()
	{
	}

	/** On the client, during loading. */
	public static void register()
	{
		MinecraftForge.EVENT_BUS.register(new HeldInput());
		// After a struggle's claim (a hold struggled out of keeps its clicks), before any menu, ability or swing; keys too,
		// so a key claimant of a lower rank is never asked for a held player (onKey below spends the rest as before).
		ClickClaims.register(CLAIMANT, ClickClaims.HELD, (mc, button) -> CrowdControl.isHeld(mc.player), true);
	}

	/** On the main thread, as every message. */
	public static void handle(final HoldMessage message)
	{
		Minecraft.getMinecraft().addScheduledTask(() -> told(message));
	}

	private static void told(HoldMessage message)
	{
		Minecraft mc = Minecraft.getMinecraft();
		if (immersivelibrary.control.HoldState.fromServer(message.entityId, message.held) && mc.player != null)
		{
			letGo(mc);
			if (mc.currentScreen instanceof GuiContainer)
			{
				mc.player.closeScreen();
			}
		}
	}

	/* As the hold starts: no mining on, no button left down, no sprinting. The server stops the hand in use. */
	private static void letGo(Minecraft mc)
	{
		quiet(mc.gameSettings);
		if (mc.playerController != null)
		{
			mc.playerController.resetBlockRemoving();
		}
		mc.player.setSprinting(false);
	}

	/*
	 * The attack and use buttons up (held down they would go on mining or using), and every press of an item key spent
	 * before vanilla reads it: attack, use, pick block, drop, inventory, swap hands, the hotbar.
	 */
	private static void quiet(GameSettings settings)
	{
		KeyBinding.setKeyBindState(settings.keyBindAttack.getKeyCode(), false);
		KeyBinding.setKeyBindState(settings.keyBindUseItem.getKeyCode(), false);
		spend(settings.keyBindAttack);
		spend(settings.keyBindUseItem);
		spend(settings.keyBindPickBlock);
		spend(settings.keyBindDrop);
		spend(settings.keyBindInventory);
		spend(settings.keyBindSwapHands);
		for (KeyBinding hotbar : settings.keyBindsHotbar)
		{
			spend(hotbar);
		}
	}

	private static void spend(KeyBinding binding)
	{
		while (binding.isPressed())
		{
			// each press read here is one vanilla never reads
		}
	}

	private static boolean held(Minecraft mc)
	{
		return mc.player != null && CrowdControl.isHeld(mc.player);
	}

	/* Keys are read after each key's own event and before vanilla acts on them, so presses are spent here */
	@SubscribeEvent
	public void onKey(InputEvent.KeyInputEvent event)
	{
		Minecraft mc = Minecraft.getMinecraft();
		if (held(mc))
		{
			quiet(mc.gameSettings);
		}
	}

	@SubscribeEvent
	public void onMouseInput(InputEvent.MouseInputEvent event)
	{
		Minecraft mc = Minecraft.getMinecraft();
		if (held(mc))
		{
			quiet(mc.gameSettings);
		}
	}

	/* And anything left from a key pressed before this tick */
	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event)
	{
		Minecraft mc = Minecraft.getMinecraft();
		if (event.phase == TickEvent.Phase.START && held(mc))
		{
			quiet(mc.gameSettings);
		}
	}

	/* The wheel changes the held item */
	@SubscribeEvent(priority = EventPriority.HIGH)
	public void onMouse(MouseEvent event)
	{
		if (event.getDwheel() != 0 && held(Minecraft.getMinecraft()))
		{
			event.setCanceled(true);
		}
	}

	/*
	 * No walking, strafing, jumping or sneaking (nor steering a mount or a boat, nor getting off it). Before other mods,
	 * so one that moves a held body itself (a polymorph's wandering sheep) still can.
	 */
	@SubscribeEvent(priority = EventPriority.HIGH)
	public void onInput(InputUpdateEvent event)
	{
		if (CrowdControl.isHeld(event.getEntityPlayer()))
		{
			MovementInput input = event.getMovementInput();
			input.moveForward = 0.0F;
			input.moveStrafe = 0.0F;
			input.forwardKeyDown = false;
			input.backKeyDown = false;
			input.leftKeyDown = false;
			input.rightKeyDown = false;
			input.jump = false;
			input.sneak = false;
		}
	}

	@SubscribeEvent
	public void onWorldUnload(WorldEvent.Unload event)
	{
		if (event.getWorld().isRemote)
		{
			immersivelibrary.control.HoldState.clear(true);
		}
	}
}
