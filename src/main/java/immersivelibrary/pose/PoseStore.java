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
 * <h3>The rules</h3>
 * <ol>
 * <li><b>Parts.</b> Each pose moves some body parts ({@link PoseParts}). Poses that move different parts play
 * together and never touch each other.</li>
 * <li><b>Priority.</b> Each pose has a priority, fixed when it is declared. A pose can't start while a pose of higher
 * priority plays on a part it moves: its start is turned away ({@link Result#BLOCKED}) and nothing changes.</li>
 * <li><b>Interruption.</b> A pose that starts interrupts every pose of the same or lower priority on a part it moves,
 * whichever mod's: those fade out as it fades in. With equal priorities, the newest start wins. A pose that is
 * already playing is kept as it is when started again ({@link Result#KEPT}).</li>
 * <li><b>Blending.</b> The interrupted poses fade out over the same ticks the new one takes to fade in (or faster, if
 * they were already going), so on every part the weights of the poses moving it add up to at most 1 at every tick: a
 * cross-fade, never two poses at full strength on one bone. Each pose's own fade in and out is linear.</li>
 * <li><b>Cleanup.</b> A pose with a longest hold stops by itself after that many ticks, fading out as it faded in, so
 * a lost stop can't leave an entity stuck. Poses that have faded out are dropped; {@link #retain} drops entities that
 * are gone, {@link #clear} everything.</li>
 * <li><b>Ownership.</b> Only a pose's own key stops it; nothing here stops another mod's pose except an interruption
 * under rule 3.</li>
 * </ol>
 */
public final class PoseStore
{
	/** Most entities posed at once, and most poses on one entity; more are turned away. */
	public static final int MAX_ENTITIES = 1024;
	public static final int MAX_POSES_PER_ENTITY = 16;
	/** Longest fade (ticks); longer ones are cut to this. */
	public static final int MAX_FADE_TICKS = 200;

	/** What a start did. */
	public enum Result
	{
		/** Now playing (fading in, or at once). */
		STARTED,
		/** It was already playing, and is kept as it is. */
		KEPT,
		/** A pose of higher priority plays on a part it moves. */
		BLOCKED,
		/** Too many entities or poses, or a bad key or parts. */
		REFUSED;

		/** True when the pose is playing after the start. */
		public boolean playing()
		{
			return this == STARTED || this == KEPT;
		}
	}

	private static final class Entry
	{
		final int parts;
		final int priority;
		float weight;
		float last;
		boolean wanted = true;
		/** Weight gained a tick while fading in, and lost a tick while fading out. */
		float inStep;
		float outStep;
		int fadeIn;
		int maxTicks;
		int ticks;

		Entry(int parts, int priority)
		{
			this.parts = parts;
			this.priority = priority;
		}
	}

	private final Map<Integer, Map<String, Entry>> entities = new HashMap<>();

	/**
	 * Puts the entity in the pose under the rules above. {@code fadeInTicks}: 0 for at once; {@code maxTicks}: the
	 * longest it holds before stopping by itself, 0 for until stopped; {@code startTicks}: ticks it has already played
	 * (a client that only now sees the entity), usually 0.
	 */
	public Result start(int entityId, String key, int parts, int priority, int fadeInTicks, int maxTicks, int startTicks)
	{
		if (key == null || !PoseParts.valid(parts))
		{
			return Result.REFUSED;
		}
		Map<String, Entry> poses = this.entities.get(entityId);
		Entry e = poses == null ? null : poses.get(key);
		if (e != null && e.wanted)
		{
			return Result.KEPT;
		}
		if (poses != null)
		{
			for (Map.Entry<String, Entry> other : poses.entrySet())
			{
				Entry o = other.getValue();
				if (o != e && o.wanted && o.priority > priority && PoseParts.overlap(o.parts, parts))
				{
					return Result.BLOCKED;
				}
			}
		}
		if (poses == null)
		{
			if (this.entities.size() >= MAX_ENTITIES)
			{
				return Result.REFUSED;
			}
			poses = new LinkedHashMap<>();
			this.entities.put(entityId, poses);
		}
		boolean fresh = e == null;
		if (fresh)
		{
			if (poses.size() >= MAX_POSES_PER_ENTITY)
			{
				if (poses.isEmpty())
				{
					this.entities.remove(entityId);
				}
				return Result.REFUSED;
			}
			e = new Entry(parts, priority);
			poses.put(key, e);
		}
		e.wanted = true;
		e.ticks = Math.max(0, startTicks);
		e.maxTicks = Math.max(0, maxTicks);
		e.fadeIn = clampFade(fadeInTicks);
		e.inStep = e.fadeIn == 0 ? 1.0F : 1.0F / e.fadeIn;
		if (e.fadeIn == 0 || e.ticks >= e.fadeIn)
		{
			e.weight = 1.0F;
			e.last = 1.0F;
		}
		else if (fresh && e.ticks > 0)
		{
			/* A late comer sees it part way through its fade in, where everyone else sees it. */
			e.weight = e.ticks * e.inStep;
			e.last = e.weight;
		}
		/* Ticks until this pose is full: every pose it interrupts is gone by then. */
		float toFull = e.fadeIn == 0 ? 0.0F : (1.0F - e.weight) * e.fadeIn;
		Iterator<Entry> it = poses.values().iterator();
		while (it.hasNext())
		{
			Entry o = it.next();
			if (o == e || !PoseParts.overlap(o.parts, parts))
			{
				continue;
			}
			o.wanted = false;
			if (toFull <= 0.0F)
			{
				it.remove();
			}
			else
			{
				o.outStep = Math.max(o.outStep, o.weight / toFull);
			}
		}
		return Result.STARTED;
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
		int fade = clampFade(fadeOutTicks);
		if (fade == 0)
		{
			poses.remove(key);
			if (poses.isEmpty())
			{
				this.entities.remove(entityId);
			}
			return;
		}
		float step = 1.0F / fade;
		/* An interrupted pose already going faster keeps its pace. */
		e.outStep = e.wanted ? step : Math.max(e.outStep, step);
		e.wanted = false;
	}

	/** Moves every pose on by one tick: fades, the pose's own clock, holds that end, and drops what has faded out. */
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
				if (e.wanted && e.maxTicks > 0 && e.ticks >= e.maxTicks)
				{
					e.wanted = false;
					e.outStep = e.inStep;
				}
				if (e.wanted)
				{
					e.weight = Math.min(1.0F, e.weight + e.inStep);
				}
				else
				{
					e.weight = Math.max(0.0F, e.weight - e.outStep);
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

	/** The sum of the weights of the entity's poses that move any of {@code parts}, part by part at most: for tests. */
	public float partWeight(int entityId, int part)
	{
		Map<String, Entry> poses = this.entities.get(entityId);
		float sum = 0.0F;
		if (poses != null)
		{
			for (Entry e : poses.values())
			{
				if (PoseParts.overlap(e.parts, part))
				{
					sum += e.weight;
				}
			}
		}
		return sum;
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
