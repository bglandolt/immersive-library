package immersivelibrary.control;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * One player's holds: each source that holds them (a werewolf's pin, a spell), and for how many more ticks. A source
 * holds for a while and holds again to keep holding, so a hold whose maker stopped (a beast gone without letting go)
 * lapses on its own instead of leaving the player stuck. Plain logic: the server keeps one per held player
 * (api.CrowdControl).
 */
public final class Holds
{
	/* Ticks left, by source, in the order the sources first held */
	private final Map<String, Integer> left = new LinkedHashMap<>();

	/**
	 * {@code source} holds the player for {@code ticks} more ticks, or as long as it already did if that is longer.
	 * Whether they were free before.
	 */
	public boolean hold(String source, int ticks)
	{
		if (source == null || source.isEmpty())
		{
			throw new IllegalArgumentException("A hold needs a source");
		}
		if (ticks <= 0)
		{
			return false;
		}
		boolean wasFree = this.left.isEmpty();
		Integer had = this.left.get(source);
		if (had == null || had < ticks)
		{
			this.left.put(source, ticks);
		}
		return wasFree;
	}

	/** {@code source} lets go. Whether the player is free now, and wasn't before. */
	public boolean release(String source)
	{
		return this.left.remove(source) != null && this.left.isEmpty();
	}

	/** A tick passes: holds count down, and those run out let go. Whether the player is free now, and wasn't before. */
	public boolean tick()
	{
		if (this.left.isEmpty())
		{
			return false;
		}
		this.left.replaceAll((source, ticks) -> ticks - 1);
		this.left.values().removeIf(ticks -> ticks <= 0);
		return this.left.isEmpty();
	}

	/** Whether anything holds the player. */
	public boolean isHeld()
	{
		return !this.left.isEmpty();
	}

	/** Whether this source holds the player. */
	public boolean has(String source)
	{
		return this.left.containsKey(source);
	}

	/** The sources that hold the player, in the order they first held. */
	public Set<String> sources()
	{
		return Collections.unmodifiableSet(this.left.keySet());
	}
}
