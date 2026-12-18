package immersivelibrary.pose;

/** A declared pose: the parts it moves, its priority and its longest hold. Pure Java. */
public final class PoseDef
{
	/** Highest priority a pose may have; higher ones are cut to this. */
	public static final int MAX_PRIORITY = 1000;
	/** Longest hold (ticks) a pose may ask for: five minutes. */
	public static final int MAX_HOLD_TICKS = 6000;

	public final int parts;
	public final int priority;
	/** 0: held until stopped. */
	public final int maxTicks;

	public PoseDef(int parts, int priority, int maxTicks)
	{
		this.parts = parts;
		this.priority = Math.max(0, Math.min(MAX_PRIORITY, priority));
		this.maxTicks = Math.max(0, Math.min(MAX_HOLD_TICKS, maxTicks));
	}

	/** True when a second declaration of the same pose asks for the same thing. */
	public boolean same(PoseDef other)
	{
		return other != null && other.parts == this.parts && other.priority == this.priority && other.maxTicks == this.maxTicks;
	}
}
