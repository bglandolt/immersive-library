package immersivelibrary.api;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.forms.FormGrants;
import immersivelibrary.net.FormSync;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

/**
 * What body each player is drawn in, decided in one place. Several mods change a player's body: ToroQuest Revamped's
 * curses and spells (a werewolf at night, a polymorph's sheep) and the bodies its forms give Immersive Combat's keystones
 * (a centaur, a wither skeleton). Each drawing its own at a render priority of its own decided who won by event order,
 * and a player could be drawn as one body while another's rules applied.
 *
 * <h3>Forms and who gives them</h3>
 * The mod that draws a form declares it ({@link #declare}), on both sides, in pre-init. Any mod then gives a player a
 * form on the server ({@link #give}), for a reason of its own (the source: a keystone, a curse) and at a priority
 * ({@link #LOOK}, {@link #TRANSFORMATION}, {@link #IMPOSED}, or a number between), and takes it back ({@link #take})
 * when the reason ends. The giver doesn't need the drawing mod: it names the form, and a form nobody declared is never
 * anyone's body, so without that mod the player is drawn as themselves.
 *
 * <h3>One body</h3>
 * A player's body ({@link #body}) is the declared form with the highest priority among those they have been given, the
 * one given first when two are level; none, and they are drawn as themselves. The server decides it; every client that
 * can see the player (and the player's own) is sent the player's forms and works out the same body. Each form's drawing
 * draws only while it is the body ({@link #isBody}), and its rules (what the body can hold, ride, how it moves) apply
 * only then.
 *
 * <h3>Attachments</h3>
 * A form either keeps the player's own model, changed (a centaur's rider, raised onto a horse), or replaces it (a
 * stand-in: a wither skeleton, a werewolf, a sheep). What a mod adds to the player's model (ears, wings, glowing eyes)
 * is drawn, and works, only while the model is: {@link #keepsModel}.
 *
 * <h3>Drawing a stand-in</h3>
 * {@code immersivelibrary.client.forms.StandIns} keeps each player's stand-in entity, copies the player's pose onto it,
 * and lets Mo' Bends give it the player's poses ({@link Poses}).
 *
 * <p>This class is the library's promise to other mods: methods here are only ever added to, never changed.</p>
 */
public final class PlayerForms
{
	/** Goes up by one when something is added here. */
	public static final int VERSION = 1;

	/** A body the player chose: a keystone's (a centaur, a wither skeleton). */
	public static final int LOOK = 100;
	/** A change that comes over the player: a curse's (a werewolf at night), a bat form. Above any look. */
	public static final int TRANSFORMATION = 200;
	/** Done to the player against their will: a polymorph. Above everything the player chose or carries. */
	public static final int IMPOSED = 300;

	/* Every form declared, by key ("modid:name"): whether it keeps the player's own model */
	private static final Map<String, Boolean> DECLARED = new LinkedHashMap<>();

	/* Server thread: each player's forms, by their UUID, so they last through death and a change of dimension */
	private static final Map<UUID, FormGrants> SERVER = new HashMap<>();
	/* Client thread: each player's forms as the server sent them, by entity id */
	private static final Map<Integer, FormGrants> CLIENT = new HashMap<>();

	/* Client thread: players drawn as ghosts, by entity id, until this world time */
	private static final Map<Integer, Long> GHOSTS = new HashMap<>();

	private static boolean warnedClientGive;

	private PlayerForms()
	{
	}

	/**
	 * Declares a form this mod draws: "modid:name". {@code keepsModel}: the player's own model is drawn, changed (a
	 * centaur's rider); false for a stand-in in its place. On both sides, in pre-init. Whether it is new.
	 */
	public static synchronized boolean declare(String modId, String name, boolean keepsModel)
	{
		String key = key(modId, name);
		if (DECLARED.containsKey(key))
		{
			return false;
		}
		DECLARED.put(key, keepsModel);
		return true;
	}

	/** Whether some mod draws this form ("modid:name"). */
	public static synchronized boolean isDeclared(String form)
	{
		return DECLARED.containsKey(form);
	}

	/** Every form declared, with whether it keeps the player's model. */
	public static synchronized Map<String, Boolean> declared()
	{
		return Collections.unmodifiableMap(new LinkedHashMap<>(DECLARED));
	}

	/** "modid:name". */
	public static String key(String modId, String name)
	{
		if (modId == null || modId.isEmpty() || name == null || name.isEmpty() || modId.indexOf(':') >= 0 || name.indexOf(':') >= 0)
		{
			throw new IllegalArgumentException("A form is named by a mod id and a name, neither empty nor with a colon: " + modId + ", " + name);
		}
		return modId + ":" + name;
	}

	/* ------------------------------------------------------------------------------------------------------------------ */

	/**
	 * Server: gives the player a form ("modid:name"), from {@code source} (this mod's reason, "modid:reason"), at a
	 * priority. Given again by the same source, its priority is updated. Every client that sees the player is told.
	 * Ignored on a client: the server decides.
	 */
	public static void give(EntityPlayer player, String form, String source, int priority)
	{
		if (onServer(player))
		{
			FormGrants grants = SERVER.computeIfAbsent(player.getUniqueID(), id -> new FormGrants());
			String before = grants.body(PlayerForms::isDeclared);
			if (grants.give(form, source, priority))
			{
				changed(player, grants, before);
			}
		}
	}

	/** Server: takes back the form {@code source} gave. */
	public static void take(EntityPlayer player, String form, String source)
	{
		FormGrants grants = onServer(player) ? SERVER.get(player.getUniqueID()) : null;
		if (grants != null)
		{
			String before = grants.body(PlayerForms::isDeclared);
			if (grants.take(form, source))
			{
				changed(player, grants, before);
			}
		}
	}

	/** Server: takes back every form {@code source} gave. */
	public static void takeAll(EntityPlayer player, String source)
	{
		FormGrants grants = onServer(player) ? SERVER.get(player.getUniqueID()) : null;
		if (grants != null)
		{
			String before = grants.body(PlayerForms::isDeclared);
			if (grants.takeAll(source))
			{
				changed(player, grants, before);
			}
		}
	}

	/** Server: whether {@code source} has given the player this form. */
	public static boolean has(EntityPlayer player, String form, String source)
	{
		FormGrants grants = onServer(player) ? SERVER.get(player.getUniqueID()) : null;
		return grants != null && grants.has(form, source);
	}

	/* ------------------------------------------------------------------------------------------------------------------ */

	/** Both sides: the player's body ("modid:name"), or null: drawn as themselves. */
	@Nullable
	public static String body(EntityPlayer player)
	{
		FormGrants grants = grants(player);
		return grants == null ? null : grants.body(PlayerForms::isDeclared);
	}

	/** Both sides: whether this form is the player's body: its drawing draws them, its rules apply. */
	public static boolean isBody(EntityPlayer player, String form)
	{
		return form.equals(body(player));
	}

	/**
	 * Both sides: whether the player's own model is drawn (no form, or one that keeps it): what a mod adds to it (ears,
	 * wings, eyes) is drawn and works only then.
	 */
	public static boolean keepsModel(EntityPlayer player)
	{
		String body = body(player);
		if (body == null)
		{
			return true;
		}
		synchronized (PlayerForms.class)
		{
			return Boolean.TRUE.equals(DECLARED.get(body));
		}
	}

	/** Both sides: whether a form given now at this priority would be the player's body (nothing they have is level or above). */
	public static boolean couldTake(EntityPlayer player, int priority)
	{
		FormGrants grants = grants(player);
		return grants == null || grants.highest(PlayerForms::isDeclared) < priority;
	}

	/* ------------------------------------------------------------------------------------------------------------------ */

	/**
	 * Client: the player is drawn as a ghost, pale and see-through, for this many ticks, whatever their body: each
	 * form's drawing (and the player's own model's, in the mod that asks) honours it ({@link #isGhost}).
	 */
	public static void ghost(Entity player, int ticks)
	{
		if (player.world.isRemote)
		{
			long now = player.world.getTotalWorldTime();
			GHOSTS.values().removeIf(until -> until <= now);
			GHOSTS.put(player.getEntityId(), now + ticks);
		}
	}

	/** Client: whether the player is drawn as a ghost now. */
	public static boolean isGhost(Entity player)
	{
		if (!player.world.isRemote)
		{
			return false;
		}
		Long until = GHOSTS.get(player.getEntityId());
		return until != null && player.world.getTotalWorldTime() < until;
	}

	/* ------------------------------------------------------------------------------------------------------------------ */

	/** The library's own: a client is told a player's forms. Client thread. */
	@Nullable
	public static String fromServer(int entityId, FormGrants grants)
	{
		FormGrants old = grants.isEmpty() ? CLIENT.remove(entityId) : CLIENT.put(entityId, grants);
		return old == null ? null : old.body(PlayerForms::isDeclared);
	}

	/** The library's own: the server's forms of this player (for sending), or null. Server thread. */
	@Nullable
	public static FormGrants serverGrants(EntityPlayer player)
	{
		return SERVER.get(player.getUniqueID());
	}

	/** The library's own: a player left the server; whoever gave them forms gives them again when they come back. */
	public static void forget(EntityPlayer player)
	{
		SERVER.remove(player.getUniqueID());
	}

	/** The library's own: the client's forms of entities no longer in its world are dropped. */
	public static void sweepClient(java.util.function.IntPredicate present)
	{
		CLIENT.keySet().removeIf(id -> !present.test(id));
		GHOSTS.keySet().removeIf(id -> !present.test(id));
	}

	/** The library's own: a world closed (client) or the server stopped. */
	public static void clear(boolean client)
	{
		if (client)
		{
			CLIENT.clear();
			GHOSTS.clear();
		}
		else
		{
			SERVER.clear();
		}
	}

	/** Every form declared, in the log. */
	public static synchronized void logForms()
	{
		for (Map.Entry<String, Boolean> entry : DECLARED.entrySet())
		{
			ImmersiveLibrary.LOG.info("Player form: {} ({})", entry.getKey(), entry.getValue() ? "keeps the player's model" : "a stand-in");
		}
	}

	@Nullable
	private static FormGrants grants(EntityPlayer player)
	{
		if (player == null || player.world == null)
		{
			return null;
		}
		return player.world.isRemote ? CLIENT.get(player.getEntityId()) : SERVER.get(player.getUniqueID());
	}

	private static boolean onServer(EntityPlayer player)
	{
		if (player == null || player.world == null)
		{
			return false;
		}
		if (player.world.isRemote)
		{
			if (!warnedClientGive)
			{
				warnedClientGive = true;
				ImmersiveLibrary.LOG.warn("A mod gave or took a player form on a client; only the server decides forms, so it was ignored", new IllegalStateException());
			}
			return false;
		}
		return true;
	}

	private static void changed(EntityPlayer player, FormGrants grants, @Nullable String before)
	{
		if (grants.isEmpty())
		{
			SERVER.remove(player.getUniqueID());
		}
		FormSync.send(player, grants);
		String after = grants.body(PlayerForms::isDeclared);
		if (before == null ? after != null : !before.equals(after))
		{
			MinecraftForge.EVENT_BUS.post(new PlayerFormEvent(player, before, after));
		}
	}
}
