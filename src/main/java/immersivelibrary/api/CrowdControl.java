package immersivelibrary.api;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.control.Holds;
import immersivelibrary.net.HoldSync;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Players held so they can take no action: crowd control, decided in one place. Several mods hold a player: ToroQuest
 * Revamped's werewolf pins them, its Sandworm swallows them, its polymorph turns them into a sheep, and a boss might
 * freeze them in ice. Each blocking what it thought of in its own way left gaps (another mod's ability key still fired
 * from inside a Sandworm), and each new hold would have been one more copy.
 *
 * <h3>Holding a player</h3>
 * A mod holds a player on the server ({@link #hold}), for a reason of its own (the source: "modid:reason") and for a
 * number of ticks, and lets go ({@link #release}) when the reason ends. A hold lapses when its ticks run out: a mod
 * holding while something lasts (a pin, a spell) holds again each tick for a few ticks ({@link #RENEWED}), so a hold
 * whose maker is gone without letting go (a beast unloaded mid-pin) frees the player on its own. Death and leaving the
 * server free a player of every hold.
 *
 * <h3>What a held player can't do</h3>
 * The library stops, for every mod at once:
 * <ul>
 * <li>walking, strafing, jumping and sneaking (the movement keys do nothing; a mod may still move the body itself, as
 * a polymorph's sheep wanders);</li>
 * <li>the attack and use buttons: each press is claimed (client.input.ClickClaims.HELD), after a struggle's claim, so a
 * hold that is struggled out of still gets its clicks;</li>
 * <li>attacking, using an item, and using or breaking a block or a creature, on both sides; mounting anything;</li>
 * <li>opening the inventory, changing the held item, swapping hands and dropping an item. Whatever the hands were
 * doing when the hold began stops, and an open inventory or container closes.</li>
 * </ul>
 * Looking around, chat and the pause menu stay free. Each mod asks {@link #isHeld} before an action of its own (an
 * ability key, a leap, a dodge): a held player takes none.
 *
 * <p>Rooted but free to act (buried to the neck and digging out) is not a hold: the mod keeps such a player's feet
 * itself.</p>
 *
 * <p>This class is the library's promise to other mods: methods here are only ever added to, never changed.</p>
 */
public final class CrowdControl
{
	/** Goes up by one when something is added here. */
	public static final int VERSION = 1;

	/**
	 * Ticks to hold for when holding again every tick while something lasts: the hold lapses this long after its maker
	 * stops, which is never long enough to notice.
	 */
	public static final int RENEWED = 5;

	/* Server thread: each held player's holds, by their UUID */
	private static final Map<UUID, Holds> SERVER = new HashMap<>();

	/* Client thread: the entity id of this client's own player while held, else -1 */
	private static int clientHeld = -1;

	private static boolean warnedClientHold;

	private CrowdControl()
	{
	}

	/**
	 * Server: {@code source} ("modid:reason") holds the player for {@code ticks} more ticks, or as long as it already did
	 * if that is longer. Held again before then, the hold goes on. Ignored on a client: the server decides.
	 */
	public static void hold(EntityPlayer player, String source, int ticks)
	{
		// A player who has left (a mod still holding a stale reference) or a mod's fake player never ticks, so its hold
		// would never run out: the one who left would rejoin held without being told. Neither takes actions to stop.
		if (player instanceof FakePlayer || (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).hasDisconnected()))
		{
			return;
		}
		if (onServer(player))
		{
			Holds holds = SERVER.computeIfAbsent(player.getUniqueID(), id -> new Holds());
			if (holds.hold(source, ticks))
			{
				// Whatever the hands were doing stops: no bow left drawn, no food eaten after all, no shield up. On the server,
				// so the client is told and the server doesn't finish it either.
				player.resetActiveHand();
				HoldSync.send(player, true);
			}
			else if (!holds.isHeld())
			{
				SERVER.remove(player.getUniqueID());
			}
		}
	}

	/** Server: {@code source} lets go of the player. Free of every hold, they can act again. */
	public static void release(EntityPlayer player, String source)
	{
		Holds holds = onServer(player) ? SERVER.get(player.getUniqueID()) : null;
		if (holds != null && holds.release(source))
		{
			SERVER.remove(player.getUniqueID());
			HoldSync.send(player, false);
		}
	}

	/**
	 * Both sides: whether anything holds the player. On a client, known only for that client's own player (no other
	 * player's actions are taken there): false for anyone else.
	 */
	public static boolean isHeld(EntityPlayer player)
	{
		if (player == null || player.world == null)
		{
			return false;
		}
		if (player.world.isRemote)
		{
			return clientHeld >= 0 && player.getEntityId() == clientHeld;
		}
		Holds holds = SERVER.get(player.getUniqueID());
		return holds != null && holds.isHeld();
	}

	/** Server: whether {@code source} holds the player. False on a client. */
	public static boolean isHeldBy(EntityPlayer player, String source)
	{
		if (player == null || player.world == null || player.world.isRemote)
		{
			return false;
		}
		Holds holds = SERVER.get(player.getUniqueID());
		return holds != null && holds.has(source);
	}

	/* ------------------------------------------------------------------------------------------------------------------ */

	/** The library's own: a server tick of a player. Holds count down; a player whose last hold ran out is told. */
	public static void tick(EntityPlayer player)
	{
		Holds holds = SERVER.get(player.getUniqueID());
		if (holds != null && holds.tick())
		{
			SERVER.remove(player.getUniqueID());
			HoldSync.send(player, false);
		}
	}

	/** The library's own: a player died; every hold on them ends. */
	public static void free(EntityPlayer player)
	{
		if (SERVER.remove(player.getUniqueID()) != null)
		{
			HoldSync.send(player, false);
		}
	}

	/** The library's own: a player left the server; their holds are forgotten. Whoever held them holds them again if it still should. */
	public static void forget(EntityPlayer player)
	{
		SERVER.remove(player.getUniqueID());
	}

	/** The library's own: whether the player is held, for sending (server). */
	public static boolean serverHeld(EntityPlayer player)
	{
		Holds holds = SERVER.get(player.getUniqueID());
		return holds != null && holds.isHeld();
	}

	/**
	 * The library's own: the client is told whether its own player (this entity) is held. Client thread. Whether they
	 * were free before and are held now.
	 */
	public static boolean fromServer(int entityId, boolean held)
	{
		boolean wasFree = clientHeld < 0;
		clientHeld = held ? entityId : -1;
		return wasFree && held;
	}

	/** The library's own: a world closed (client) or the server stopped. */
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

	private static boolean onServer(EntityPlayer player)
	{
		if (player == null || player.world == null)
		{
			return false;
		}
		if (player.world.isRemote)
		{
			if (!warnedClientHold)
			{
				warnedClientHold = true;
				ImmersiveLibrary.LOG.warn("A mod held or released a player on a client; only the server decides holds, so it was ignored", new IllegalStateException());
			}
			return false;
		}
		return true;
	}
}
