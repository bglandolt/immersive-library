package immersivelibrary.pose;

/**
 * The body parts a pose moves, as bits, so two poses that move the same part can be told apart from two that don't. A
 * pose that moves only the right arm (a sword swing) can play with one that moves only the left (a raised shield);
 * two that both move the right arm can't, and the rules in {@link PoseStore} decide which one shows.
 */
public final class PoseParts
{
	public static final int HEAD = 1;
	public static final int BODY = 1 << 1;
	public static final int RIGHT_ARM = 1 << 2;
	public static final int LEFT_ARM = 1 << 3;
	public static final int LEGS = 1 << 4;

	public static final int ARMS = RIGHT_ARM | LEFT_ARM;
	/** Everything above the hips. */
	public static final int UPPER = HEAD | BODY | ARMS;
	/** Every part: the safe choice for a pose that moves the whole body. */
	public static final int WHOLE = UPPER | LEGS;

	private PoseParts()
	{
	}

	/** True for a mask of one or more known parts and nothing else. */
	public static boolean valid(int parts)
	{
		return parts != 0 && (parts & ~WHOLE) == 0;
	}

	/** True when the two masks share a part. */
	public static boolean overlap(int a, int b)
	{
		return (a & b) != 0;
	}
}
