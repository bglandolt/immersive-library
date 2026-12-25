package immersivelibrary.control;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import immersivelibrary.net.HoldSync;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The library's own side of crowd control (api.CrowdControl): who is held, and the hooks the library's events and
 * messages call. Kept out of the api package so no other mod comes to depend on them.
 */
public final class HoldState
{
	/* Server thread: each held player's holds, by their UUID */
	public static final Map<UUID, Holds> SERVER = new HashMap<>();

	/* Client thread: the entity id of this client's own player while held, else -1 */
	private static int clientHeld = -1;

	private HoldState()
	{
	}

	/** Client: the entity id of this client's own player while held, else -1. */
	public static int clientHeld()
	{
		return clientHeld;
	}

	/** A server tick of a player. Holds count down; a player whose last hold ran out is told. */
	public static void tick(EntityPlayer player)
	{
		Holds holds = SERVER.get(player.getUniqueID());
		if (holds != null && holds.tick())
		{
			SERVER.remove(player.getUniqueID());
			HoldSync.send(player, false);
		}
	}

	/** A player died; every hold on them ends. */
	public static void free(EntityPlayer player)
	{
		if (SERVER.remove(player.getUniqueID()) != null)
		{
			HoldSync.send(player, false);
		}
	}

	/** A player left the server; their holds are forgotten. Whoever held them holds them again if it still should. */
	public static void forget(EntityPlayer player)
	{
		SERVER.remove(player.getUniqueID());
	}

	/** Whether the player is held, for sending (server). */
	public static boolean serverHeld(EntityPlayer player)
	{
		Holds holds = SERVER.get(player.getUniqueID());
		return holds != null && holds.isHeld();
	}

	/**
	 * The client is told whether its own player (this entity) is held. Client thread. Whether they were free before and
	 * are held now.
	 */
	public static boolean fromServer(int entityId, boolean held)
	{
		boolean wasFree = clientHeld < 0;
		clientHeld = held ? entityId : -1;
		return wasFree && held;
	}

	/** A world closed (client) or the server stopped. */
	public static void clear(boolean client)
	{
		if (client)
		{
			clientHeld = -1;
		}
		else
		{
			SERVER.clear();
		}
	}
}
