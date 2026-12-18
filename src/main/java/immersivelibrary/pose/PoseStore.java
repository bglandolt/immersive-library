package immersivelibrary.pose;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * Which poses each entity is in right now, by entity id and pose key ("modid:name"), and how far each has faded in.
 * Pure Java (no Minecraft), so it can be tested on its own. Used on the client's main thread only.
 *
 * <p>A pose fades in over the ticks its start asks for and out over the ticks its stop asks for, so an animator that
 * reads the weight blends in and out without popping. Starting a pose that is already playing keeps it as it is;
 * starting one that is fading out plays it again from its first tick. Finished poses are dropped, so only entities
 * that are posed right now cost anything.</p>
 */
public final class PoseStore
{
	/** Most entities posed at once, and most poses on one entity; more are turned away. */
	public static final int MAX_ENTITIES = 1024;
	public static final int MAX_POSES_PER_ENTITY = 16;
	/** Longest fade (ticks); longer ones are cut to this. */
	public static final int MAX_FADE_TICKS = 200;

	private static final class Entry
	{
		float weight;
		float last;
		boolean wanted = true;
		int fadeIn;
		int fadeOut;
		int ticks;
	}

	private final Map<Integer, Map<String, Entry>> entities = new HashMap<>();

	/**
	 * Puts the entity in the pose, fading in over {@code fadeInTicks} (0: at once). False when the store is full.
	 */
	public boolean start(int entityId, String key, int fadeInTicks)
	{
		if (key == null)
		{
			return false;
		}
		Map<String, Entry> poses = this.entities.get(entityId);
		if (poses == null)
		{
			if (this.entities.size() >= MAX_ENTITIES)
			{
				return false;
			}
			poses = new LinkedHashMap<>();
			this.entities.put(entityId, poses);
		}
		Entry e = poses.get(key);
		if (e == null)
		{
			if (poses.size() >= MAX_POSES_PER_ENTITY)
			{
				return false;
			}
			e = new Entry();
			poses.put(key, e);
		}
		else if (!e.wanted)
		{
			e.ticks = 0;
		}
		e.wanted = true;
		e.fadeIn = clampFade(fadeInTicks);
		if (e.fadeIn == 0)
		{
			e.weight = 1.0F;
			e.last = 1.0F;
		}
		return true;
	}

	/** Takes the entity out of the pose, fading out over {@code fadeOutTicks} (0: at once). */
	public void stop(int entityId, String key, int fadeOutTicks)
	{
		Map<String, Entry> poses = this.entities.get(entityId);
		Entry e = poses == null ? null : poses.get(key);
		if (e == null)
		{
			return;
		}
		e.wanted = false;
		e.fadeOut = clampFade(fadeOutTicks);
		if (e.fadeOut == 0)
		{
			poses.remove(key);
			if (poses.isEmpty())
			{
				this.entities.remove(entityId);
			}
		}
	}

	/** Moves every pose on by one tick: fades, the pose's own clock, and drops what has faded out. */
	public void tick()
	{
		Iterator<Map<String, Entry>> outer = this.entities.values().iterator();
		while (outer.hasNext())
		{
			Map<String, Entry> poses = outer.next();
			Iterator<Entry> inner = poses.values().iterator();
			while (inner.hasNext())
			{
				Entry e = inner.next();
				e.last = e.weight;
				e.ticks++;
				if (e.wanted)
				{
					e.weight = e.fadeIn == 0 ? 1.0F : Math.min(1.0F, e.weight + 1.0F / e.fadeIn);
				}
				else
				{
					e.weight = e.fadeOut == 0 ? 0.0F : Math.max(0.0F, e.weight - 1.0F / e.fadeOut);
					if (e.weight <= 0.0F)
					{
						inner.remove();
					}
				}
			}
			if (poses.isEmpty())
			{
				outer.remove();
			}
		}
	}

	/** How far the entity is in the pose, 0-1, between the last tick and this one ({@code partialTicks} 0-1). */
	public float weight(int entityId, String key, float partialTicks)
	{
		Entry e = find(entityId, key);
		return e == null ? 0.0F : e.last + (e.weight - e.last) * clampPartial(partialTicks);
	}

	/** Ticks since the pose started (with the part of a tick), or 0 when the entity isn't in it. */
	public float ticks(int entityId, String key, float partialTicks)
	{
		Entry e = find(entityId, key);
		return e == null ? 0.0F : e.ticks + clampPartial(partialTicks);
	}

	/** True while the entity is in the pose, fading in or held (not while it fades out). */
	public boolean isPlaying(int entityId, String key)
	{
		Entry e = find(entityId, key);
		return e != null && e.wanted;
	}

	/** Drops every pose of entities {@code alive} says are gone. */
	public void retain(IntPredicate alive)
	{
		this.entities.keySet().removeIf(id -> !alive.test(id));
	}

	/** Drops every pose of one entity at once. */
	public void forget(int entityId)
	{
		this.entities.remove(entityId);
	}

	/** Drops everything (leaving a world). */
	public void clear()
	{
		this.entities.clear();
	}

	/** Entities posed right now. */
	public int size()
	{
		return this.entities.size();
	}

	private Entry find(int entityId, String key)
	{
		Map<String, Entry> poses = this.entities.get(entityId);
		return poses == null ? null : poses.get(key);
	}

	private static int clampFade(int ticks)
	{
		return Math.max(0, Math.min(MAX_FADE_TICKS, ticks));
	}

	private static float clampPartial(float partialTicks)
	{
		return partialTicks < 0.0F ? 0.0F : partialTicks > 1.0F ? 1.0F : partialTicks;
	}
}
