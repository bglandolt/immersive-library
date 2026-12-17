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

	static float clamp01(float v)
	{
		if (Float.isNaN(v))
		{
			return 0.0F;
		}
		return Math.max(0.0F, Math.min(1.0F, v));
	}
}
