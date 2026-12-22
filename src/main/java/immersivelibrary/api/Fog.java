package immersivelibrary.api;

/**
 * One fog a mod asks for: its colour, how thick it is, and how long it takes to come and go. Immutable.
 *
 * <ul>
 * <li><b>Colour</b> is the fog's colour in full daylight, as 0xRRGGBB. It dims with the daylight (and with rain), so a
 * light grey fog is dark at night instead of glowing.</li>
 * <li><b>Thickness</b> runs from 0 (no change) to 1 (a few blocks of sight). 0.5 leaves about half the view distance;
 * 0.9 leaves about 25 blocks at 12 chunks.</li>
 * <li><b>Fade</b> is in ticks (20 a second): how long the fog takes to come in, and by default to go.</li>
 * </ul>
 *
 * <p>Three kinds (added in {@link FogApi} version 2; {@link #of} is the first and is unchanged):</p>
 * <ul>
 * <li>{@link #of}: linear fog, drawn by bringing the world's own fog nearer.</li>
 * <li>{@link #exponential}: a fog that thickens past what linear fog can show. Its thickness is a place on one ramp:
 * up to 0.5 the world's linear fog closes in to {@link #EXPONENTIAL_HALFWAY} blocks, and from 0.5 it is exponential
 * (EXP2) fog, thickening until 1/16 of a thing is left at {@link #thickestSight} blocks at 1. The colour turns as far as
 * the thickness, so a half-thick haze is half coloured.</li>
 * <li>{@link #tint}: colour only, as multipliers of the brightness of the fog beneath, so it shifts the hue (toward
 * violet, say) and keeps day and night as they are.</li>
 * </ul>
 */
public final class Fog
{
	public static final float MIN_THICKNESS = 0.0F;
	public static final float MAX_THICKNESS = 1.0F;
	public static final int MAX_FADE_TICKS = 20 * 60;

	/** Exponential fog: where the linear half of the ramp ends (blocks, or the view distance if that is less). */
	public static final float EXPONENTIAL_HALFWAY = 48.0F;
	/** Exponential fog at thickness 1, by default: 1/16 of a thing is left this many blocks away. */
	public static final float DEFAULT_THICKEST_SIGHT = 21.0F;
	/** The nearest and farthest {@link #thickestSight} accepted (blocks). */
	public static final float MIN_THICKEST_SIGHT = 4.0F;
	public static final float MAX_THICKEST_SIGHT = 256.0F;
	/** By default a fog's colour at night is this share of its daylight colour: the sky's own (0.2 by night). */
	public static final float DEFAULT_NIGHT_SHARE = 0.2F;
	/** A tint's multipliers run from 0 to this. */
	public static final float MAX_TINT = 2.0F;

	/** The kinds of fog; see the class comment. */
	public enum Kind
	{
		LINEAR, EXPONENTIAL, TINT
	}

	private final int colour;
	private final float thickness;
	private final int fadeTicks;
	private final Kind kind;
	private final float thickestSight;
	private final float colourShare;
	private final float nightShare;
	private final float tintRed;
	private final float tintGreen;
	private final float tintBlue;

	private Fog(int colour, float thickness, int fadeTicks)
	{
		this(Kind.LINEAR, colour, thickness, fadeTicks, DEFAULT_THICKEST_SIGHT, 1.0F, DEFAULT_NIGHT_SHARE, 1.0F, 1.0F, 1.0F);
	}

	private Fog(Kind kind, int colour, float thickness, int fadeTicks, float thickestSight, float colourShare, float nightShare, float tintRed,
			float tintGreen, float tintBlue)
	{
		this.kind = kind == null ? Kind.LINEAR : kind;
		this.colour = colour & 0xFFFFFF;
		this.thickness = this.kind == Kind.TINT ? 0.0F : clamp(thickness);
		this.fadeTicks = Math.max(0, Math.min(MAX_FADE_TICKS, fadeTicks));
		this.thickestSight = Float.isNaN(thickestSight) ? DEFAULT_THICKEST_SIGHT
				: Math.max(MIN_THICKEST_SIGHT, Math.min(MAX_THICKEST_SIGHT, thickestSight));
		this.colourShare = clamp(colourShare);
		this.nightShare = clamp(nightShare);
		this.tintRed = tint(tintRed);
		this.tintGreen = tint(tintGreen);
		this.tintBlue = tint(tintBlue);
	}

	/** A fog of colour 0xRRGGBB; thickness is clamped to 0-1 and fade to 0-1200 ticks. */
	public static Fog of(int colour, float thickness, int fadeTicks)
	{
		return new Fog(colour, thickness, fadeTicks);
	}

	/**
	 * An exponential fog of colour 0xRRGGBB: thickness 0-1 along its ramp (0.5: linear fog closed to
	 * {@link #EXPONENTIAL_HALFWAY} blocks; 1: exponential fog leaving 1/16 at {@link #thickestSight}, 21 blocks unless
	 * {@link #withThickestSight} says otherwise). Its colour turns as far as its thickness ({@link #withColourShare}
	 * changes that). Fade 0-1200 ticks.
	 */
	public static Fog exponential(int colour, float thickness, int fadeTicks)
	{
		float t = clamp(thickness);
		return new Fog(Kind.EXPONENTIAL, colour, t, fadeTicks, DEFAULT_THICKEST_SIGHT, t, DEFAULT_NIGHT_SHARE, 1.0F, 1.0F, 1.0F);
	}

	/**
	 * A tint: no thickness, only colour. Each channel of the fog beneath becomes its brightness (the mean of its three
	 * channels) times that channel's multiplier (0-2, capped at full), turned {@code amount} (0-1) of the way. So
	 * {@code tint(0.95F, 0.72F, 1.25F, 0.45F, 40)} leans any fog toward violet and leaves night as dark as it was.
	 */
	public static Fog tint(float red, float green, float blue, float amount, int fadeTicks)
	{
		int shown = (channel(red) << 16) | (channel(green) << 8) | channel(blue);
		return new Fog(Kind.TINT, shown, 0.0F, fadeTicks, DEFAULT_THICKEST_SIGHT, amount, DEFAULT_NIGHT_SHARE, red, green, blue);
	}

	/** A copy whose exponential fog leaves 1/16 at {@code blocks} (4-256) at thickness 1. Other kinds ignore it. */
	public Fog withThickestSight(float blocks)
	{
		return new Fog(this.kind, this.colour, this.thickness, this.fadeTicks, blocks, this.colourShare, this.nightShare, this.tintRed, this.tintGreen,
				this.tintBlue);
	}

	/** A copy whose colour turns {@code share} (0-1) of the way at full strength. Default: 1 ({@link #of}), the thickness ({@link #exponential}), the amount ({@link #tint}). */
	public Fog withColourShare(float share)
	{
		return new Fog(this.kind, this.colour, this.thickness, this.fadeTicks, this.thickestSight, share, this.nightShare, this.tintRed, this.tintGreen,
				this.tintBlue);
	}

	/**
	 * A copy whose colour at night is {@code share} (0-1) of its daylight colour, in between by the daylight. Default
	 * {@link #DEFAULT_NIGHT_SHARE}: it dims as the sky does. A tint ignores it (it keeps the brightness beneath).
	 */
	public Fog withNightShare(float share)
	{
		return new Fog(this.kind, this.colour, this.thickness, this.fadeTicks, this.thickestSight, this.colourShare, share, this.tintRed, this.tintGreen,
				this.tintBlue);
	}

	/** A copy with another thickness (0-1), all else the same; an exponential fog's colour share follows it unless set. */
	public Fog withThickness(float thickness)
	{
		float share = this.kind == Kind.EXPONENTIAL && this.colourShare == this.thickness ? clamp(thickness) : this.colourShare;
		return new Fog(this.kind, this.colour, thickness, this.fadeTicks, this.thickestSight, share, this.nightShare, this.tintRed, this.tintGreen,
				this.tintBlue);
	}

	public Kind kind()
	{
		return this.kind;
	}

	public boolean isExponential()
	{
		return this.kind == Kind.EXPONENTIAL;
	}

	public boolean isTint()
	{
		return this.kind == Kind.TINT;
	}

	public int colour()
	{
		return this.colour;
	}

	public float red()
	{
		return ((this.colour >> 16) & 0xFF) / 255.0F;
	}

	public float green()
	{
		return ((this.colour >> 8) & 0xFF) / 255.0F;
	}

	public float blue()
	{
		return (this.colour & 0xFF) / 255.0F;
	}

	public float thickness()
	{
		return this.thickness;
	}

	public int fadeTicks()
	{
		return this.fadeTicks;
	}

	/** Exponential fog: blocks where 1/16 is left at thickness 1. */
	public float thickestSight()
	{
		return this.thickestSight;
	}

	/** How far the colour turns at full strength, 0-1. */
	public float colourShare()
	{
		return this.colourShare;
	}

	/** The colour at night as a share of its daylight colour, 0-1. */
	public float nightShare()
	{
		return this.nightShare;
	}

	/** A tint's multipliers (1 for other kinds). */
	public float tintRed()
	{
		return this.tintRed;
	}

	public float tintGreen()
	{
		return this.tintGreen;
	}

	public float tintBlue()
	{
		return this.tintBlue;
	}

	/** True for a fog {@link #of} would make: what a client with only the first version of the library can draw. */
	public boolean isPlain()
	{
		return this.kind == Kind.LINEAR && this.colourShare == 1.0F && this.nightShare == DEFAULT_NIGHT_SHARE;
	}

	/** Rebuilds a fog from its parts (the library's network message). */
	public static Fog fromParts(Kind kind, int colour, float thickness, int fadeTicks, float thickestSight, float colourShare, float nightShare,
			float tintRed, float tintGreen, float tintBlue)
	{
		return new Fog(kind, colour, thickness, fadeTicks, thickestSight, colourShare, nightShare, tintRed, tintGreen, tintBlue);
	}

	/**
	 * Reads "#RRGGBB", "RRGGBB" or "0xRRGGBB". Throws IllegalArgumentException for anything else, with a message a
	 * player can act on.
	 */
	public static int parseColour(String text)
	{
		if (text == null)
		{
			throw new IllegalArgumentException("no colour given");
		}
		String s = text.trim();
		if (s.startsWith("#"))
		{
			s = s.substring(1);
		}
		else if (s.startsWith("0x") || s.startsWith("0X"))
		{
			s = s.substring(2);
		}
		if (s.length() != 6)
		{
			throw new IllegalArgumentException("colour \"" + text + "\" must be 6 hex digits, like \"#8a9a7b\"");
		}
		try
		{
			return Integer.parseInt(s, 16);
		}
		catch (NumberFormatException e)
		{
			throw new IllegalArgumentException("colour \"" + text + "\" must be 6 hex digits, like \"#8a9a7b\"");
		}
	}

	private static float clamp(float t)
	{
		if (Float.isNaN(t))
		{
			return MIN_THICKNESS;
		}
		return Math.max(MIN_THICKNESS, Math.min(MAX_THICKNESS, t));
	}

	private static float tint(float m)
	{
		if (Float.isNaN(m))
		{
			return 1.0F;
		}
		return Math.max(0.0F, Math.min(MAX_TINT, m));
	}

	private static int channel(float m)
	{
		return Math.round(Math.min(1.0F, tint(m)) * 255.0F);
	}

	@Override
	public boolean equals(Object o)
	{
		if (!(o instanceof Fog))
		{
			return false;
		}
		Fog f = (Fog) o;
		return f.kind == this.kind && f.colour == this.colour && f.thickness == this.thickness && f.fadeTicks == this.fadeTicks
				&& f.thickestSight == this.thickestSight && f.colourShare == this.colourShare && f.nightShare == this.nightShare
				&& f.tintRed == this.tintRed && f.tintGreen == this.tintGreen && f.tintBlue == this.tintBlue;
	}

	@Override
	public int hashCode()
	{
		int h = (this.colour * 31 + Float.floatToIntBits(this.thickness)) * 31 + this.fadeTicks;
		if (this.isPlain())
		{
			return h;
		}
		h = h * 31 + this.kind.ordinal();
		h = h * 31 + Float.floatToIntBits(this.thickestSight);
		h = h * 31 + Float.floatToIntBits(this.colourShare);
		h = h * 31 + Float.floatToIntBits(this.nightShare);
		h = h * 31 + Float.floatToIntBits(this.tintRed);
		h = h * 31 + Float.floatToIntBits(this.tintGreen);
		return h * 31 + Float.floatToIntBits(this.tintBlue);
	}

	@Override
	public String toString()
	{
		switch (this.kind)
		{
			case EXPONENTIAL:
				return String.format("Fog[exponential #%06x, thickness %.2f, thickest %.0f blocks, fade %d ticks]", this.colour, this.thickness,
						this.thickestSight, this.fadeTicks);
			case TINT:
				return String.format("Fog[tint %.2f/%.2f/%.2f, amount %.2f, fade %d ticks]", this.tintRed, this.tintGreen, this.tintBlue, this.colourShare,
						this.fadeTicks);
			default:
				return String.format("Fog[#%06x, thickness %.2f, fade %d ticks]", this.colour, this.thickness, this.fadeTicks);
		}
	}
}
