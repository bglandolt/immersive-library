package immersivelibrary.fog;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import immersivelibrary.api.Fog;

/**
 * Every fog asked for right now, by source, and how far each has faded in. Pure Java (no Minecraft), so it can be
 * tested on its own. Used on the client's main thread only.
 *
 * <p>Several sources mix without clashing: the thickest one sets how far you can see, and the colours are averaged,
 * weighted by how thick and how far faded in each is. A source asking again replaces its own fog and keeps how far it
 * had faded in, so a change never pops.</p>
 */
public final class FogStack
{
	/** Most sources at once; more are turned away, so a runaway caller can't grow this without end. */
	public static final int MAX_SOURCES = 32;
	/** Longest source id. */
	public static final int MAX_SOURCE_LENGTH = 64;

	private static final class Entry
	{
		Fog fog;
		float strength;
		float last;
		boolean wanted = true;
		int fadeOut;
	}

	/** What the mixed fog is at a moment; null from {@link #mix} means no fog of ours. */
	public static final class Mix
	{
		public final float red;
		public final float green;
		public final float blue;
		/** How far the colour is turned toward ours, 0-1. */
		public final float colourAmount;
		/** 0-1, already scaled by how far each fog has faded in. */
		public final float thickness;

		Mix(float red, float green, float blue, float colourAmount, float thickness)
		{
			this.red = red;
			this.green = green;
			this.blue = blue;
			this.colourAmount = colourAmount;
			this.thickness = thickness;
		}
	}

	private final Map<String, Entry> entries = new LinkedHashMap<>();

	/** True when the source id is one a caller may use. */
	public static boolean validSource(String source)
	{
		return source != null && !source.isEmpty() && source.length() <= MAX_SOURCE_LENGTH;
	}

	/**
	 * Shows the source's fog, fading in over its fade time, or changes the fog it already shows. False when the id
	 * isn't valid or {@link #MAX_SOURCES} other sources are showing.
	 */
	public boolean request(String source, Fog fog)
	{
		if (!validSource(source) || fog == null)
		{
			return false;
		}
		Entry e = this.entries.get(source);
		if (e == null)
		{
			if (this.entries.size() >= MAX_SOURCES)
			{
				return false;
			}
			e = new Entry();
			this.entries.put(source, e);
		}
		e.fog = fog;
		e.wanted = true;
		return true;
	}

	/**
	 * Fades the source's fog out over {@code fadeTicks}, or over its own fade time when {@code fadeTicks} is below
	 * 0. 0 takes it away at once. Nothing happens for a source that shows nothing.
	 */
	public void release(String source, int fadeTicks)
	{
		Entry e = source == null ? null : this.entries.get(source);
		if (e == null)
		{
			return;
		}
		e.wanted = false;
		e.fadeOut = fadeTicks < 0 ? e.fog.fadeTicks() : Math.min(Fog.MAX_FADE_TICKS, fadeTicks);
		if (e.fadeOut == 0)
		{
			this.entries.remove(source);
		}
	}

	/** Takes every fog away at once (leaving a world). */
	public void clear()
	{
		this.entries.clear();
	}

	public boolean isEmpty()
	{
		return this.entries.isEmpty();
	}

	public int size()
	{
		return this.entries.size();
	}

	/** True when the source shows fog, fading or not. */
	public boolean has(String source)
	{
		return this.entries.containsKey(source);
	}

	/** One client tick: every fog moves one step toward in or out; ones fully out are dropped. */
	public void tick()
	{
		Iterator<Entry> it = this.entries.values().iterator();
		while (it.hasNext())
		{
			Entry e = it.next();
			e.last = e.strength;
			if (e.wanted)
			{
				int fade = e.fog.fadeTicks();
				e.strength = fade <= 0 ? 1.0F : Math.min(1.0F, e.strength + 1.0F / fade);
			}
			else
			{
				e.strength = e.fadeOut <= 0 ? 0.0F : Math.max(0.0F, e.strength - 1.0F / e.fadeOut);
				if (e.strength <= 0.0F && e.last <= 0.0F)
				{
					it.remove();
				}
			}
		}
	}

	/**
	 * The mixed fog between the last tick and this one ({@code partial} 0-1), or null when nothing shows.
	 */
	public Mix mix(float partial)
	{
		if (this.entries.isEmpty())
		{
			return null;
		}
		float p = Math.max(0.0F, Math.min(1.0F, partial));
		float thickness = 0.0F;
		float amount = 0.0F;
		float r = 0.0F;
		float g = 0.0F;
		float b = 0.0F;
		float weights = 0.0F;
		for (Entry e : this.entries.values())
		{
			float s = e.last + (e.strength - e.last) * p;
			if (s <= 0.0F)
			{
				continue;
			}
			thickness = Math.max(thickness, s * e.fog.thickness());
			amount = Math.max(amount, s);
			// A thin fog still counts a little toward the colour, so a colour-only fog (thickness 0) still tints.
			float w = s * Math.max(0.05F, e.fog.thickness());
			r += e.fog.red() * w;
			g += e.fog.green() * w;
			b += e.fog.blue() * w;
			weights += w;
		}
		if (weights <= 0.0F)
		{
			return null;
		}
		return new Mix(r / weights, g / weights, b / weights, amount, thickness);
	}
}
