package immersivelibrary.net;

import java.util.Set;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.api.PlayerForms;
import immersivelibrary.forms.FormGrants;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Sends each player's forms from the server to the player and to everyone who can see them (Forge's tracking), and to a
 * player who comes near later. A respawned player, or one in a new dimension, is a new entity on their client: their
 * forms are sent again. Server thread only.
 */
@Mod.EventBusSubscriber(modid = ImmersiveLibrary.MODID)
public final class FormSync
{
	private FormSync()
	{
	}

	/** The player's forms (none: drawn as themselves), to them and everyone who sees them. */
	public static void send(EntityPlayer player, FormGrants grants)
	{
		FormMessage message = new FormMessage(player.getEntityId(), grants);
		if (player.world instanceof WorldServer)
		{
			Set<? extends EntityPlayer> watching = ((WorldServer) player.world).getEntityTracker().getTrackingPlayers(player);
			for (EntityPlayer other : watching)
			{
				sendTo(other, message);
			}
		}
		sendTo(player, message);
	}

	private static void sendTo(EntityPlayer player, FormMessage message)
	{
		if (player instanceof EntityPlayerMP && LibNetwork.hasLibrary((EntityPlayerMP) player))
		{
			LibNetwork.CHANNEL.sendTo(message, (EntityPlayerMP) player);
		}
	}

	/** A player comes near another: that one's forms. */
	@SubscribeEvent
	public static void onStartTracking(StartTracking event)
	{
		if (event.getTarget() instanceof EntityPlayer)
		{
			EntityPlayer target = (EntityPlayer) event.getTarget();
			FormGrants grants = PlayerForms.serverGrants(target);
			if (grants != null && !grants.isEmpty())
			{
				sendTo(event.getEntityPlayer(), new FormMessage(target.getEntityId(), grants));
			}
			else
			{
				// Drawn as themselves, said every time: a watcher who lost sight of them just before their form was taken
				// still holds the old body for them (dropped only by the client's sweep), and would draw it again.
				FormMessage none = new FormMessage();
				none.entityId = target.getEntityId();
				sendTo(event.getEntityPlayer(), none);
			}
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

	/* Gone from the server: whoever gave forms gives them again at the next login */
	@SubscribeEvent
	public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event)
	{
		PlayerForms.forget(event.player);
	}

	private static void again(EntityPlayer player)
	{
		FormGrants grants = PlayerForms.serverGrants(player);
		if (grants != null && !grants.isEmpty())
		{
			sendTo(player, new FormMessage(player.getEntityId(), grants));
		}
	}
}
