package immersivelibrary.pose;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * The server's note of which poses it has sent out and which are still playing, so a player who only now comes near
 * an entity (starts tracking it) is sent the poses it is already in, part way through. Pure Java; server thread only.
 * Holds nothing while nothing is posed: entries go when stopped, when their longest hold has passed, or when the
 * entity is gone.
 */
public final class PoseLedger
{
	/** Most entities noted at once; more are not noted (their poses still go out, but not to late comers). */
	public static final int MAX_ENTITIES = 4096;

	/** One pose still playing: what a late comer needs to start it where it is. */
	public static final class Held
	{
		public final String key;
		public final int parts;
		public final int priority;
		public final int fadeIn;
		public final int maxTicks;
		public final long startedAt;

		Held(String key, int parts, int priority, int fadeIn, int maxTicks, long startedAt)
		{
			this.key = key;
			this.parts = parts;
			this.priority = priority;
			this.fadeIn = fadeIn;
			this.maxTicks = maxTicks;
			this.startedAt = startedAt;
		}

		/** Ticks it has played at {@code now}. */
		public int playedAt(long now)
		{
			return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, now - this.startedAt));
		}

		boolean over(long now)
		{
			return this.maxTicks > 0 && now - this.startedAt >= this.maxTicks;
		}
	}

	private final Map<Integer, Map<String, Held>> entities = new HashMap<>();

	/**
	 * Notes a pose sent out at {@code now} (the world's clock), under the same rules every client applies to it
	 * (PoseStore), so a late comer is sent what the others see: a pose blocked by a higher priority on a part it moves
	 * is not noted; one that starts takes out every pose of the same or lower priority on a part it moves (they were
	 * interrupted); one still playing is kept as it is, its clock running. Returns whether the pose is noted as
	 * playing.
	 */
	public boolean start(int entityId, String key, int parts, int priority, int fadeIn, int maxTicks, long now)
	{
		Map<String, Held> poses = this.entities.get(entityId);
		Held was = poses == null ? null : poses.get(key);
		if (was != null && !was.over(now))
		{
			return true;
		}
		if (poses != null)
		{
			for (Held other : poses.values())
			{
				if (other != was && !other.over(now) && other.priority > priority && PoseParts.overlap(other.parts, parts))
				{
					return false;
				}
			}
		}
		if (poses == null)
		{
			if (this.entities.size() >= MAX_ENTITIES)
			{
				return false;
			}
			poses = new LinkedHashMap<>();
			this.entities.put(entityId, poses);
		}
		/* Interrupted, or (this pose's own last run) over: either way gone on every client. */
		poses.values().removeIf(other -> PoseParts.overlap(other.parts, parts));
		if (poses.size() >= PoseStore.MAX_POSES_PER_ENTITY)
		{
			return false;
		}
		poses.put(key, new Held(key, parts, priority, fadeIn, maxTicks, now));
		return true;
	}

	/** Forgets a pose that was stopped. */
	public void stop(int entityId, String key)
	{
		Map<String, Held> poses = this.entities.get(entityId);
		if (poses != null && poses.remove(key) != null && poses.isEmpty())
		{
			this.entities.remove(entityId);
		}
	}

	/** The entity's poses still playing at {@code now}, oldest first (so a late comer applies them in order). */
	public List<Held> playing(int entityId, long now)
	{
		List<Held> out = new ArrayList<>();
		Map<String, Held> poses = this.entities.get(entityId);
		if (poses != null)
		{
			for (Held h : poses.values())
			{
				if (!h.over(now))
				{
					out.add(h);
				}
			}
		}
		return out;
	}

	/** Drops holds that have passed and entities {@code alive} says are gone. */
	public void sweep(long now, IntPredicate alive)
	{
		Iterator<Map.Entry<Integer, Map<String, Held>>> it = this.entities.entrySet().iterator();
		while (it.hasNext())
		{
			Map.Entry<Integer, Map<String, Held>> entry = it.next();
			if (!alive.test(entry.getKey()))
			{
				it.remove();
				continue;
			}
			entry.getValue().values().removeIf(h -> h.over(now));
			if (entry.getValue().isEmpty())
			{
				it.remove();
			}
		}
	}

	public void forget(int entityId)
	{
		this.entities.remove(entityId);
	}

	public void clear()
	{
		this.entities.clear();
	}

	public boolean isEmpty()
	{
		return this.entities.isEmpty();
	}

	public int size()
	{
		return this.entities.size();
	}
}
