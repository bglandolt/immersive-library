package immersivelibrary.control;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.api.CrowdControl;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * What a held player can't do, on both sides: hit anything, use an item, or use or break a block or a creature. On the
 * client these stop the action before it is sent (only the client's own player is known there); on the server they
 * stop whatever gets through. Cancelled first of every listener, so no mod acts on an action a held player never took.
 * Mounting needs a click on the mount, so it is stopped with the rest; a mod may still seat a held player itself.
 * <p>
 * And the server's bookkeeping: holds count down each tick of the player, and end with death or leaving the server.
 */
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID)
public final class HoldRules
{
	private HoldRules()
	{
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onAttack(AttackEntityEvent event)
	{
		stop(event, event.getEntityPlayer());
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onRightClickItem(PlayerInteractEvent.RightClickItem event)
	{
		stop(event, event.getEntityPlayer());
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event)
	{
		stop(event, event.getEntityPlayer());
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event)
	{
		stop(event, event.getEntityPlayer());
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onEntityInteract(PlayerInteractEvent.EntityInteract event)
	{
		stop(event, event.getEntityPlayer());
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event)
	{
		stop(event, event.getEntityPlayer());
	}

	/*
	 * A dig under way when the hold began finishes on the server without a left click (the stop-digging packet, or the
	 * delayed finish of a block broken faster than the client said): only this event comes, so it is stopped too.
	 */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void onBreakBlock(BlockEvent.BreakEvent event)
	{
		stop(event, event.getPlayer());
	}

	private static void stop(Event event, EntityPlayer player)
	{
		if (CrowdControl.isHeld(player))
		{
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		if (event.side == Side.SERVER && event.phase == TickEvent.Phase.END)
		{
			CrowdControl.tick(event.player);
		}
	}

	/* Last, so a death another mod cancelled (the player lives on) keeps its holds */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDeath(LivingDeathEvent event)
	{
		if (event.getEntityLiving() instanceof EntityPlayer && !event.getEntityLiving().world.isRemote)
		{
			CrowdControl.free((EntityPlayer) event.getEntityLiving());
		}
	}

	@SubscribeEvent
	public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event)
	{
		CrowdControl.forget(event.player);
	}
}
