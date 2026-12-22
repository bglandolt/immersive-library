package immersivelibrary.fog;

/**
 * The sums behind the fog, pure Java so they can be tested. The client handler reads the fog vanilla (or another mod)
 * has just set and only ever makes it thicker, never thinner, so a dimension's own thick fog or a boss's stays.
 */
public final class FogMath
{
	/** At thickness 1 the fog ends this many blocks away. */
	public static final float NEAREST_END = 6.0F;
	/** At thickness 1 the fog starts at this share of its end, so the nearest blocks keep their look. */
	public static final float NEAR_START_SHARE = 0.2F;

	private FogMath()
	{
	}

	/**
	 * Where linear fog starts and ends, as {start, end} in blocks, given where it starts and ends without ours and our
	 * thickness (0-1). Thickness 0 gives the base back unchanged. Never further out than the base.
	 */
	public static float[] range(float baseStart, float baseEnd, float thickness)
	{
		float t = clamp01(thickness);
		float nearest = Math.min(NEAREST_END, baseEnd);
		float end = baseEnd + (nearest - baseEnd) * t;
		float nearStart = Math.min(baseStart, end * NEAR_START_SHARE);
		float start = baseStart + (nearStart - baseStart) * t;
		if (start > end)
		{
			start = end;
		}
		return new float[] { start, end };
	}

	/**
	 * The fog colour channel turned toward ours: {@code base} is the colour without ours, {@code ours} our colour in
	 * full daylight, {@code light} the daylight 0-1 (ours dims with it), {@code amount} how far to turn, 0-1.
	 */
	public static float channel(float base, float ours, float light, float amount)
	{
		float target = clamp01(ours) * clamp01(light);
		return base + (target - base) * clamp01(amount);
	}

	/** Where exponential (EXP2) fog leaves 1/16 of a thing, as density times distance: the square root of ln 16. */
	public static final float EXP2_SIXTEENTH = 1.665F;
	/** Where exponential fog leaves 2% (the square root of ln 50): handed on as the linear end, for shader packs. */
	public static final float EXP2_GONE = 1.978F;

	/** How the fog is drawn this frame: linear from start to end, or exponential (EXP2) at a density. */
	public static final class Shape
	{
		public final boolean exponential;
		/** Linear fog: where it starts and ends (blocks). Exponential: 0 and where it leaves 2%. */
		public final float start;
		public final float end;
		/** Exponential fog's density (0 for linear). */
		public final float density;

		Shape(boolean exponential, float start, float end, float density)
		{
			this.exponential = exponential;
			this.start = start;
			this.end = end;
			this.density = density;
		}

		static Shape linear(float start, float end)
		{
			return new Shape(false, start, end, 0.0F);
		}

		static Shape exp2(float density)
		{
			return new Shape(true, 0.0F, EXP2_GONE / density, density);
		}
	}

	/**
	 * An exponential fog's place on its ramp ({@code ramp} 0-1: its thickness times how far it has faded in): where 1/16
	 * of a thing is left (blocks). Up to 0.5 this is the linear fog's end closing evenly from {@code baseEnd} to the
	 * halfway distance ({@link immersivelibrary.api.Fog#EXPONENTIAL_HALFWAY}, or {@code baseEnd} if less, never nearer
	 * than {@code thickest}); from 0.5 it closes evenly on to {@code thickest}.
	 */
	public static float exponentialEnd(float baseEnd, float ramp, float thickest)
	{
		float t = clamp01(ramp);
		float sight = Math.min(thickest, baseEnd);
		float halfway = Math.max(sight, Math.min(immersivelibrary.api.Fog.EXPONENTIAL_HALFWAY, baseEnd));
		if (t < 0.5F)
		{
			return baseEnd + (halfway - baseEnd) * (t / 0.5F);
		}
		return halfway + (sight - halfway) * ((t - 0.5F) / 0.5F);
	}

	/**
	 * How the fog is drawn, all fogs together. {@code baseStart}/{@code baseEnd} are the world's own linear fog;
	 * {@code linearThickness} the linear fogs' mixed thickness ({@link #range}); {@code ramps}/{@code thickest} each
	 * exponential fog's ramp place and thickest sight. Never thinner than the base.
	 * <ul>
	 * <li>No exponential fog past halfway: linear, each fog's start and end, the nearest of each. An exponential fog in
	 * its first half brings the start in to the camera as its end closes in (so at halfway linear and exponential fog
	 * agree at the half and the 1/16 points, and the one turns into the other without a jump).</li>
	 * <li>One past halfway: exponential, at the greatest density any fog asks for. A linear fog counts as the density
	 * that leaves 2% where it ends.</li>
	 * </ul>
	 */
	public static Shape shape(float baseStart, float baseEnd, float linearThickness, float[] ramps, float[] thickest)
	{
		float[] lin = range(baseStart, baseEnd, linearThickness);
		float start = lin[0];
		float end = lin[1];
		float density = 0.0F;
		int n = ramps == null ? 0 : Math.min(ramps.length, thickest == null ? 0 : thickest.length);
		for (int i = 0; i < n; i++)
		{
			float ramp = clamp01(ramps[i]);
			if (ramp <= 0.0F)
			{
				continue;
			}
			float e = exponentialEnd(baseEnd, ramp, thickest[i]);
			if (ramp < 0.5F)
			{
				start = Math.min(start, baseStart * (1.0F - ramp / 0.5F));
				end = Math.min(end, e);
			}
			else
			{
				density = Math.max(density, EXP2_SIXTEENTH / Math.max(1.0F, e));
			}
		}
		if (start > end)
		{
			start = end;
		}
		if (density <= 0.0F)
		{
			return Shape.linear(start, end);
		}
		if (end < baseEnd)
		{
			density = Math.max(density, EXP2_GONE / Math.max(1.0F, end));
		}
		return Shape.exp2(density);
	}

	/**
	 * How bright a fog's colour is, as a share of its daylight colour: {@code night} by night, 1 by full day, in
	 * between by the sky's brightness ({@code sun}, 0.2 by night to 1). With the default night share 0.2 this is the
	 * sky's brightness itself.
	 */
	public static float light(float sun, float night)
	{
		if (night == immersivelibrary.api.Fog.DEFAULT_NIGHT_SHARE)
		{
			return clamp01(sun);
		}
		float day = clamp01((sun - 0.2F) / 0.8F);
		float n = clamp01(night);
		return n + (1.0F - n) * day;
	}

	/**
	 * A tint on a fog colour {@code rgb} (changed in place): each channel turned {@code amount} (0-1) of the way toward
	 * the colour's brightness (its three channels' mean) times that channel's multiplier, capped at 1.
	 */
	public static void tint(float[] rgb, float red, float green, float blue, float amount)
	{
		float a = clamp01(amount);
		if (a <= 0.0F)
		{
			return;
		}
		float bright = (rgb[0] + rgb[1] + rgb[2]) / 3.0F;
		rgb[0] += (Math.min(1.0F, bright * red) - rgb[0]) * a;
		rgb[1] += (Math.min(1.0F, bright * green) - rgb[1]) * a;
		rgb[2] += (Math.min(1.0F, bright * blue) - rgb[2]) * a;
	}

	static float clamp01(float v)
	{
		if (Float.isNaN(v))
		{
			return 0.0F;
		}
		return Math.max(0.0F, Math.min(1.0F, v));
	}
}
