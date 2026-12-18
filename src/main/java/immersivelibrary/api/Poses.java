package immersivelibrary.api;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import immersivelibrary.ImmersiveLibrary;
import immersivelibrary.pose.PoseNames;
import immersivelibrary.pose.PoseStore;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Poses that a mod puts players and mobs in, drawn by Mo' Bends (which this library requires). A mod declares its
 * poses once, then starts and stops them on entities on the client; Mo' Bends animators and extensions read each one
 * by name, and blend the bones themselves:
 * <ul>
 * <li>{@code {"modid:name": []}}: how far the entity is in the pose, 0-1, faded in and out smoothly;</li>
 * <li>{@code {"modid:name_ticks": []}}: ticks since it started, for a pose that plays through (a lunge, a bow).</li>
 * </ul>
 * Both apply to every living entity, players included, so one extension of {@code mobends:player} (a JSON file in the
 * mod's own resources, {@code assets/<modid>/bends/extensions/}) can pose the player for a mod's move, and a mob's
 * model definition or animator can read them too. The library holds no animations itself: each mod ships its own JSON.
 *
 * <p>How to use it:</p>
 * <ol>
 * <li>In pre-init, on both sides: {@link #declare}{@code ("bettercombat", "parry")}. Mo' Bends reads the names when
 * it starts, so a pose declared later is turned away.</li>
 * <li>On the client's main thread, when the entity starts or stops the move: {@link #start}, {@link #stop}. What a
 * remote player or a mob is doing reaches each client however the mod already sends it; this library sends nothing.</li>
 * </ol>
 *
 * <p>Off the client (a dedicated server, or the integrated server's thread), start and stop do nothing. Players can
 * turn every pose off on their client (config: Poses &gt; Show Poses From Mods): the poses then read 0. Leaving a world
 * clears them all.</p>
 *
 * <p>This class is the library's promise to other mods: methods here are only ever added to, never changed.</p>
 */
public final class Poses
{
	/** Goes up by one when something is added here. */
	public static final int VERSION = 1;

	/** Every pose on this client. Client main thread only. */
	private static final PoseStore CLIENT = new PoseStore();
	/** Every pose declared, by mod id. */
	private static final Map<String, Set<String>> DECLARED = new LinkedHashMap<>();

	private Poses()
	{
	}

	/**
	 * Declares a pose for Mo' Bends to read as "modid:name". Call in pre-init, on both sides. The name is snake_case,
	 * starts with a letter, is at most 32 long and doesn't end in "_ticks". Returns false for a bad name, or once Mo'
	 * Bends no longer takes new names (its animators have started loading), and logs why. Declaring a pose twice is fine.
	 */
	public static synchronized boolean declare(String modId, String name)
	{
		if (!PoseNames.validModId(modId) || !PoseNames.validName(name))
		{
			ImmersiveLibrary.LOG.warn("Pose '{}' of mod '{}' not declared: a mod id and a snake_case name are needed.", name, modId);
			return false;
		}
		Set<String> names = DECLARED.get(modId);
		if (names != null && names.contains(name))
		{
			return true;
		}
		if (FMLCommonHandler.instance().getSide() == Side.CLIENT && !immersivelibrary.client.mobends.MoBendsPoses.declare(modId, name))
		{
			ImmersiveLibrary.LOG.warn("Pose '{}:{}' not declared: Mo' Bends no longer takes new names. Declare poses in pre-init.", modId, name);
			return false;
		}
		if (names == null)
		{
			names = new LinkedHashSet<>();
			DECLARED.put(modId, names);
		}
		names.add(name);
		return true;
	}

	/** True when the pose has been declared. */
	public static synchronized boolean isDeclared(String modId, String name)
	{
		Set<String> names = DECLARED.get(modId);
		return names != null && names.contains(name);
	}

	/** The poses one mod has declared, in the order it declared them. */
	public static synchronized Set<String> declared(String modId)
	{
		Set<String> names = DECLARED.get(modId);
		return names == null ? Collections.<String>emptySet() : Collections.unmodifiableSet(new LinkedHashSet<>(names));
	}

	/**
	 * Puts the entity in a declared pose, fading in over {@code fadeInTicks} (0: at once, at most 200). Starting a pose
	 * that is playing keeps it; starting one that is fading out plays it again from its first tick. Returns false off
	 * the client, for a pose not declared, or when too many are playing (1024 entities, 16 poses on one).
	 */
	public static boolean start(Entity entity, String modId, String name, int fadeInTicks)
	{
		if (!onClient(entity) || !isDeclared(modId, name))
		{
			return false;
		}
		return CLIENT.start(entity.getEntityId(), PoseNames.key(modId, name), fadeInTicks);
	}

	/** Takes the entity out of the pose, fading out over {@code fadeOutTicks} (0: at once, at most 200). */
	public static void stop(Entity entity, String modId, String name, int fadeOutTicks)
	{
		if (onClient(entity))
		{
			CLIENT.stop(entity.getEntityId(), PoseNames.key(modId, name), fadeOutTicks);
		}
	}

	/** True while the entity is in the pose (fading in or held; not while it fades out). Client only. */
	public static boolean isPlaying(Entity entity, String modId, String name)
	{
		return onClient(entity) && CLIENT.isPlaying(entity.getEntityId(), PoseNames.key(modId, name));
	}

	/**
	 * How far the entity is in the pose, 0-1, at {@code partialTicks} between ticks: what Mo' Bends reads. For a mod's
	 * own drawing where Mo' Bends doesn't draw (first person, a model of its own). Client only; 0 elsewhere.
	 */
	public static float weight(Entity entity, String modId, String name, float partialTicks)
	{
		return onClient(entity) ? CLIENT.weight(entity.getEntityId(), PoseNames.key(modId, name), partialTicks) : 0.0F;
	}

	/** The library's own store. Not for other mods: use the methods above. */
	public static PoseStore clientStore()
	{
		return CLIENT;
	}

	private static boolean onClient(Entity entity)
	{
		return entity != null && entity.world != null && entity.world.isRemote;
	}
}
