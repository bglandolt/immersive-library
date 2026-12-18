package immersivelibrary.fog;

/** The sums behind a face in the fog (api.FogFace): how solid it is, and when it is looked at. Pure Java. */
public final class FogFaceMath
{
	private FogFaceMath()
	{
	}

	/**
	 * How solid a face is, 0 to {@code maxAlpha}: the fog's thickness, times its life's envelope (in over
	 * {@code comeShare} of its life, out over {@code goShare}), times how far it has come out of the fog by distance
	 * ({@code far} blocks off: none from {@code emergeFar}, all from {@code emergeNear}), times how far it has not yet
	 * dissolved. Each part eased (smoothstep), so nothing pops.
	 */
	public static float alpha(float maxAlpha, float thickness, int age, int maxAge, float comeShare, float goShare, double far, double emergeFar,
			double emergeNear, int dissolvedFor, int dissolveTicks)
	{
		float life = maxAge <= 0 ? 1.0F : (float) age / maxAge;
		float in = comeShare <= 0.0F ? 1.0F : life / comeShare;
		float out = goShare <= 0.0F ? 1.0F : (1.0F - life) / goShare;
		float envelope = Math.min(1.0F, Math.min(in, out));
		float emerging = emergeFar <= emergeNear ? (far <= emergeNear ? 1.0F : 0.0F) : (float) ((emergeFar - far) / (emergeFar - emergeNear));
		float dissolving = dissolvedFor < 0 ? 1.0F : 1.0F - (float) dissolvedFor / Math.max(1, dissolveTicks);
		return maxAlpha * clamp01(thickness) * smooth(envelope) * smooth(emerging) * smooth(dissolving);
	}

	/**
	 * Whether a viewer looking along ({@code lookX}, {@code lookY}, {@code lookZ}), a unit vector, looks within
	 * {@code degrees} of something at ({@code toX}, {@code toY}, {@code toZ}) from the eyes. Never for 0 degrees.
	 */
	public static boolean lookedAt(double lookX, double lookY, double lookZ, double toX, double toY, double toZ, float degrees)
	{
		if (degrees <= 0.0F)
		{
			return false;
		}
		double far = Math.sqrt(toX * toX + toY * toY + toZ * toZ);
		if (far < 1.0E-6D)
		{
			return true;
		}
		double cos = (lookX * toX + lookY * toY + lookZ * toZ) / far;
		return cos > Math.cos(Math.toRadians(degrees));
	}

	/** Smoothstep of t, clamped to 0-1. */
	public static float smooth(float t)
	{
		t = clamp01(t);
		return t * t * (3.0F - 2.0F * t);
	}

	private static float clamp01(float t)
	{
		return t < 0.0F ? 0.0F : t > 1.0F ? 1.0F : t;
	}
}
