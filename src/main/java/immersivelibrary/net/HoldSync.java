package immersivelibrary.net;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.api.CrowdControl;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Tells a player whether they are held, from the server; only them, since only their own client acts for them. A player
 * respawned (out of the End) or in a new dimension is a new entity on their client: told again. Server thread only.
 */
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID)
public final class HoldSync
{
	private HoldSync()
	{
	}

	public static void send(EntityPlayer player, boolean held)
	{
		if (player instanceof EntityPlayerMP && LibNetwork.hasLibrary((EntityPlayerMP) player))
		{
			LibNetwork.CHANNEL.sendTo(new HoldMessage(player.getEntityId(), held), (EntityPlayerMP) player);
		}
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event)
	{
		again(event.player);
	}

	@SubscribeEvent
	public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event)
	{
		again(event.player);
	}

	private static void again(EntityPlayer player)
	{
		if (CrowdControl.serverHeld(player))
		{
			send(player, true);
		}
	}
}
