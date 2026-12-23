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
		private static final float[] NONE = new float[0];

		public final float red;
		public final float green;
		public final float blue;
		/** How far the colour is turned toward ours, 0-1. */
		public final float colourAmount;
		/** Linear fogs' thickness, 0-1, already scaled by how far each fog has faded in. */
		public final float thickness;
		/** The colour's brightness at night as a share of its daylight colour (weighted like the colour). */
		public final float nightShare;
		/** The tints' multipliers (weighted mean) and how far they turn, 0-1. */
		public final float tintRed;
		public final float tintGreen;
		public final float tintBlue;
		public final float tintAmount;
		/** Each exponential fog's place on its ramp (thickness times faded in), and its thickest sight; same length. */
		public final float[] exponentialRamps;
		public final float[] exponentialThickest;

		Mix(float red, float green, float blue, float colourAmount, float thickness)
		{
			this(red, green, blue, colourAmount, thickness, Fog.DEFAULT_NIGHT_SHARE, 1.0F, 1.0F, 1.0F, 0.0F, NONE, NONE);
		}

		Mix(float red, float green, float blue, float colourAmount, float thickness, float nightShare, float tintRed, float tintGreen, float tintBlue,
				float tintAmount, float[] exponentialRamps, float[] exponentialThickest)
		{
			this.red = red;
			this.green = green;
			this.blue = blue;
			this.colourAmount = colourAmount;
			this.thickness = thickness;
			this.nightShare = nightShare;
			this.tintRed = tintRed;
			this.tintGreen = tintGreen;
			this.tintBlue = tintBlue;
			this.tintAmount = tintAmount;
			this.exponentialRamps = exponentialRamps;
			this.exponentialThickest = exponentialThickest;
		}

		/**
		 * How thick the fog is at all, 0-1: the linear fogs' thickness, or an exponential fog's place on its ramp, whichever is more. Fog
		 * faces fade with this, so they show under an exponential fog too ({@link #thickness} leaves those out).
		 */
		public float strongest()
		{
			float most = this.thickness;
			for (float r : this.exponentialRamps)
			{
				most = Math.max(most, r);
			}
			return most;
		}

		/** True when an exponential fog shows at all. */
		public boolean hasExponential()
		{
			for (float r : this.exponentialRamps)
			{
				if (r > 0.0F)
				{
					return true;
				}
			}
			return false;
		}

		/** True when an exponential fog is past the halfway of its ramp, so the fog is drawn exponential. */
		public boolean exponentialPastHalfway()
		{
			for (float r : this.exponentialRamps)
			{
				if (r >= 0.5F)
				{
					return true;
				}
			}
			return false;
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
		float night = 0.0F;
		float weights = 0.0F;
		float tr = 0.0F;
		float tg = 0.0F;
		float tb = 0.0F;
		float tintAmount = 0.0F;
		float tintWeights = 0.0F;
		float[] ramps = new float[this.entries.size()];
		float[] thickest = new float[this.entries.size()];
		int exponentials = 0;
		for (Entry e : this.entries.values())
		{
			float s = e.last + (e.strength - e.last) * p;
			if (s <= 0.0F)
			{
				continue;
			}
			Fog f = e.fog;
			if (f.isTint())
			{
				float w = s * Math.max(0.05F, f.colourShare());
				tr += f.tintRed() * w;
				tg += f.tintGreen() * w;
				tb += f.tintBlue() * w;
				tintWeights += w;
				tintAmount = Math.max(tintAmount, s * f.colourShare());
				continue;
			}
			if (f.isExponential())
			{
				ramps[exponentials] = s * f.thickness();
				thickest[exponentials] = f.thickestSight();
				exponentials++;
			}
			else
			{
				thickness = Math.max(thickness, s * f.thickness());
			}
			amount = Math.max(amount, s * f.colourShare());
			// A thin fog still counts a little toward the colour, so a colour-only fog (thickness 0) still tints.
			float w = s * Math.max(0.05F, f.thickness());
			r += f.red() * w;
			g += f.green() * w;
			b += f.blue() * w;
			night += f.nightShare() * w;
			weights += w;
		}
		if (weights <= 0.0F && tintWeights <= 0.0F)
		{
			return null;
		}
		if (exponentials < ramps.length)
		{
			ramps = java.util.Arrays.copyOf(ramps, exponentials);
			thickest = java.util.Arrays.copyOf(thickest, exponentials);
		}
		float red = weights > 0.0F ? r / weights : 0.0F;
		float green = weights > 0.0F ? g / weights : 0.0F;
		float blue = weights > 0.0F ? b / weights : 0.0F;
		float nightShare = weights > 0.0F ? night / weights : Fog.DEFAULT_NIGHT_SHARE;
		// Back to the exact default when every fog uses it, so the old fogs draw exactly as before.
		if (Math.abs(nightShare - Fog.DEFAULT_NIGHT_SHARE) < 1.0e-6F)
		{
			nightShare = Fog.DEFAULT_NIGHT_SHARE;
		}
		if (tintWeights <= 0.0F)
		{
			return new Mix(red, green, blue, amount, thickness, nightShare, 1.0F, 1.0F, 1.0F, 0.0F, ramps, thickest);
		}
		return new Mix(red, green, blue, amount, thickness, nightShare, tr / tintWeights, tg / tintWeights, tb / tintWeights, tintAmount, ramps,
				thickest);
	}
}
