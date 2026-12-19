package immersivelibrary.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.pose.PoseDef;
import immersivelibrary.pose.PoseNames;
import immersivelibrary.pose.PoseParts;
import immersivelibrary.pose.PoseStore;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Poses that a mod puts players and mobs in. The library holds the shared part only: which entity is in which pose,
 * how far each has faded in, the rules for poses that meet on one body part, and sending them to the players who can
 * see the entity. Each mod keeps its own moves: the animation JSON (or its own drawing) and when a move starts.
 *
 * <h3>Who draws them</h3>
 * When Mo' Bends 2.0.0-alpha.3 or later is installed, its animators and extensions read each pose by name, and blend
 * the bones themselves:
 * <ul>
 * <li>{@code {"modid:name": []}}: how far the entity is in the pose, 0-1, faded in and out smoothly;</li>
 * <li>{@code {"modid:name_ticks": []}}: ticks since it started, for a pose that plays through (a lunge, a bow).</li>
 * </ul>
 * Both apply to every living entity, players included, so one extension of {@code mobends:player} (a JSON file in the
 * mod's own resources, {@code assets/<modid>/bends/extensions/}) can pose the player for a mod's move. Mo' Bends is
 * optional for the library: without it every call here still works, and {@link #weight} still reads each pose for a
 * mod's own drawing (first person, a model of its own), but nothing else draws them. A mod whose moves need Mo' Bends
 * requires it itself. The library never loads a Mo' Bends class unless Mo' Bends is installed and this is a client.
 *
 * <h3>When poses meet</h3>
 * Each pose is declared with the parts it moves ({@link PoseParts}), a priority ({@link #AMBIENT}, {@link #ACTION},
 * {@link #REACTION}, or a number between) and a longest hold. A pose can't start over a higher-priority pose on a part
 * it moves; it interrupts the same or lower priority there, cross-fading, so two poses never both pull a bone at
 * full strength; a pose with a longest hold stops by itself. {@link PoseStore} has the rules in full.
 *
 * <h3>How to use it</h3>
 * <ol>
 * <li>In pre-init, on both sides: {@link #declare}{@code ("bettercombat", "parry", PoseParts.UPPER, Poses.ACTION, 40)}.
 * Mo' Bends reads the names when it starts, so a pose declared later is turned away.</li>
 * <li>When the move starts or stops: {@link #start}, {@link #stop}. On the client, it poses the entity on this client
 * only (the player's own move, shown at once). On the server, it is sent to every player near enough to see the
 * entity (tracking it) whose client has the library, and to the entity itself if it is a player; a player who comes
 * near later is sent the poses still playing, part way through. {@link #startForOthers} and {@link #stopForOthers}
 * leave out the player themself, for a move their own client already posed.</li>
 * </ol>
 *
 * <p>Players can turn every pose off on their client (config: Poses &gt; Show Poses From Mods): the poses then read
 * 0. Leaving a world clears them all.</p>
 *
 * <p>This class is the library's promise to other mods: methods here are only ever added to, never changed.</p>
 */
public final class Poses
{
	/** Goes up by one when something is added here. 2: {@link #poseAs}. */
	public static final int VERSION = 2;

	/** Idle and talk: anything else takes the part. */
	public static final int AMBIENT = 100;
	/** A move the entity chose: an attack, a parry, a cast. */
	public static final int ACTION = 200;
	/** Something done to the entity: a stagger, being held, being thrown. Nothing the entity chooses cuts in. */
	public static final int REACTION = 300;

	/** Every pose on this client. Client main thread only. */
	private static final PoseStore CLIENT = new PoseStore();
	/*
	 * Client: stand-ins drawn in an entity's place (PlayerForms), and the id of the entity whose poses each takes. An
	 * entity counts as equal to any other with its id, and a stand-in made on a client can share its id with an entity
	 * the server sent: each entry keeps its own stand-in, so only that one object takes the poses
	 */
	private static final java.util.Map<Entity, PosedAs> POSED_AS = new java.util.WeakHashMap<>();

	private static final class PosedAs
	{
		private final java.lang.ref.WeakReference<Entity> standIn;
		private final int entityId;

		private PosedAs(Entity standIn, int entityId)
		{
			this.standIn = new java.lang.ref.WeakReference<>(standIn);
			this.entityId = entityId;
		}
	}

	/** Every pose declared, by key ("modid:name"). */
	private static final Map<String, PoseDef> DECLARED = new LinkedHashMap<>();

	private Poses()
	{
	}

	/** Declares a pose of the whole body at {@link #ACTION} priority, held until stopped. */
	public static boolean declare(String modId, String name)
	{
		return declare(modId, name, PoseParts.WHOLE, ACTION, 0);
	}

	/**
	 * Declares a pose: the parts it moves ({@link PoseParts}), its priority (0-1000) and the longest it holds before it
	 * stops by itself ({@code maxTicks}, at most 6000; 0 for until stopped). Call in pre-init, on both sides, with the
	 * same values on both. The name is snake_case, starts with a letter, is at most 32 long and doesn't end in
	 * "_ticks". Returns false for a bad name or parts, for a pose declared before with other values, or once Mo' Bends
	 * no longer takes new names (its animators have started loading), and logs why. Declaring a pose twice the same
	 * way is fine.
	 */
	public static synchronized boolean declare(String modId, String name, int parts, int priority, int maxTicks)
	{
		if (!PoseNames.validModId(modId) || !PoseNames.validName(name) || !PoseParts.valid(parts))
		{
			ImmersiveLibrary.LOG.warn("Pose '{}' of mod '{}' not declared: a mod id, a snake_case name and its parts are needed.", name, modId);
			return false;
		}
		String key = PoseNames.key(modId, name);
		PoseDef def = new PoseDef(parts, priority, maxTicks);
		PoseDef was = DECLARED.get(key);
		if (was != null)
		{
			if (!was.same(def))
			{
				ImmersiveLibrary.LOG.warn("Pose '{}' not declared again: it was declared before with other parts, priority or hold.", key);
			}
			return was.same(def);
		}
		if (FMLCommonHandler.instance().getSide() == Side.CLIENT && Loader.isModLoaded(ImmersiveLibrary.MOBENDS)
				&& !immersivelibrary.client.mobends.MoBendsPoses.declare(modId, name))
		{
			ImmersiveLibrary.LOG.warn("Pose '{}' not declared: Mo' Bends no longer takes new names. Declare poses in pre-init.", key);
			return false;
		}
		DECLARED.put(key, def);
		return true;
	}

	/** True when the pose has been declared. */
	public static synchronized boolean isDeclared(String modId, String name)
	{
		return DECLARED.containsKey(PoseNames.key(modId, name));
	}

	/** The poses one mod has declared, in the order it declared them. */
	public static synchronized Set<String> declared(String modId)
	{
		Set<String> names = new LinkedHashSet<>();
		String prefix = modId + ":";
		for (String key : DECLARED.keySet())
		{
			if (key.startsWith(prefix))
			{
				names.add(key.substring(prefix.length()));
			}
		}
		return Collections.unmodifiableSet(names);
	}

	/**
	 * Puts the entity in a declared pose, fading in over {@code fadeInTicks} (0: at once, at most 200), under the
	 * rules above. On the client: true when it plays now (started, or kept because it was playing); false for a pose
	 * not declared, one blocked by a higher priority, or when too many are playing (1024 entities, 16 poses on one).
	 * On the server: sends it, and true when it was declared.
	 */
	public static boolean start(Entity entity, String modId, String name, int fadeInTicks)
	{
		return start(entity, modId, name, fadeInTicks, true);
	}

	/** Takes the entity out of the pose, fading out over {@code fadeOutTicks} (0: at once, at most 200). Either side. */
	public static void stop(Entity entity, String modId, String name, int fadeOutTicks)
	{
		stop(entity, modId, name, fadeOutTicks, true);
	}

	/** On the server: as {@link #start}, but not sent to the entity itself (a player whose own client posed it). */
	public static boolean startForOthers(Entity entity, String modId, String name, int fadeInTicks)
	{
		return start(entity, modId, name, fadeInTicks, false);
	}

	/** On the server: as {@link #stop}, but not sent to the entity itself. */
	public static void stopForOthers(Entity entity, String modId, String name, int fadeOutTicks)
	{
		stop(entity, modId, name, fadeOutTicks, false);
	}

	/** True while the entity is in the pose (fading in or held; not while it fades out). Client only. */
	public static boolean isPlaying(Entity entity, String modId, String name)
	{
		return onClient(entity) && CLIENT.isPlaying(posedId(entity), PoseNames.key(modId, name));
	}

	/**
	 * How far the entity is in the pose, 0-1, at {@code partialTicks} between ticks: what Mo' Bends reads. For a mod's
	 * own drawing where Mo' Bends doesn't draw (first person, a model of its own). Client only; 0 elsewhere, and 0
	 * when the player has turned poses off.
	 */
	public static float weight(Entity entity, String modId, String name, float partialTicks)
	{
		return onClient(entity) && immersivelibrary.LibraryConfig.POSES.enabled ? CLIENT.weight(posedId(entity), PoseNames.key(modId, name), partialTicks) : 0.0F;
	}

	/**
	 * Client: {@code standIn}, an entity drawn in {@code entity}'s place and never added to the world (a player's
	 * wither skeleton, werewolf or sheep), takes {@code entity}'s poses: Mo' Bends and {@link #weight} read them for it.
	 * The library's stand-ins (PlayerForms) do this themselves.
	 */
	public static void poseAs(Entity standIn, Entity entity)
	{
		if (standIn.world != null && standIn.world.isRemote)
		{
			POSED_AS.put(standIn, new PosedAs(standIn, entity.getEntityId()));
		}
	}

	/** Client: the id whose poses this entity takes: its own, or the entity it stands in for ({@link #poseAs}). */
	public static int posedId(Entity entity)
	{
		PosedAs posed = POSED_AS.isEmpty() ? null : POSED_AS.get(entity);
		return posed != null && posed.standIn.get() == entity ? posed.entityId : entity.getEntityId();
	}

	/** The library's own store. Not for other mods: use the methods above. */
	public static PoseStore clientStore()
	{
		return CLIENT;
	}

	/** The declared pose under a key, or null. Not for other mods. */
	public static synchronized PoseDef definition(String key)
	{
		return DECLARED.get(key);
	}

	/**
	 * A pose from the server, on the client's main thread: started part way through ({@code playedTicks}) or stopped.
	 * A pose this client never declared (a mod only the server has) is left alone. Not for other mods.
	 */
	public static void fromServer(int entityId, String modId, String name, boolean start, int fadeTicks, int playedTicks)
	{
		String key = PoseNames.key(modId, name);
		PoseDef def = definition(key);
		if (def == null)
		{
			return;
		}
		if (start)
		{
			CLIENT.start(entityId, key, def.parts, def.priority, fadeTicks, def.maxTicks, playedTicks);
		}
		else
		{
			CLIENT.stop(entityId, key, fadeTicks);
		}
	}

	private static boolean start(Entity entity, String modId, String name, int fadeInTicks, boolean toSelf)
	{
		if (entity == null || entity.world == null)
		{
			return false;
		}
		String key = PoseNames.key(modId, name);
		PoseDef def = definition(key);
		if (def == null)
		{
			return false;
		}
		if (!entity.world.isRemote)
		{
			immersivelibrary.net.PoseSync.start(entity, modId, name, fadeInTicks, def.maxTicks, toSelf);
			return true;
		}
		return CLIENT.start(entity.getEntityId(), key, def.parts, def.priority, fadeInTicks, def.maxTicks, 0).playing();
	}

	private static void stop(Entity entity, String modId, String name, int fadeOutTicks, boolean toSelf)
	{
		if (entity == null || entity.world == null || !isDeclared(modId, name))
		{
			return;
		}
		if (!entity.world.isRemote)
		{
			immersivelibrary.net.PoseSync.stop(entity, modId, name, fadeOutTicks, toSelf);
			return;
		}
		CLIENT.stop(entity.getEntityId(), PoseNames.key(modId, name), fadeOutTicks);
	}

	private static boolean onClient(Entity entity)
	{
		return entity != null && entity.world != null && entity.world.isRemote;
	}
}
