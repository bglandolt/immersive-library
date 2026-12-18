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
 */
public final class Fog
{
	public static final float MIN_THICKNESS = 0.0F;
	public static final float MAX_THICKNESS = 1.0F;
	public static final int MAX_FADE_TICKS = 20 * 60;

	private final int colour;
	private final float thickness;
	private final int fadeTicks;

	private Fog(int colour, float thickness, int fadeTicks)
	{
		this.colour = colour & 0xFFFFFF;
		this.thickness = clamp(thickness);
		this.fadeTicks = Math.max(0, Math.min(MAX_FADE_TICKS, fadeTicks));
	}

	/** A fog of colour 0xRRGGBB; thickness is clamped to 0-1 and fade to 0-1200 ticks. */
	public static Fog of(int colour, float thickness, int fadeTicks)
	{
		return new Fog(colour, thickness, fadeTicks);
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

	@Override
	public boolean equals(Object o)
	{
		if (!(o instanceof Fog))
		{
			return false;
		}
		Fog f = (Fog) o;
		return f.colour == this.colour && f.thickness == this.thickness && f.fadeTicks == this.fadeTicks;
	}

	@Override
	public int hashCode()
	{
		return (this.colour * 31 + Float.floatToIntBits(this.thickness)) * 31 + this.fadeTicks;
	}

	@Override
	public String toString()
	{
		return String.format("Fog[#%06x, thickness %.2f, fade %d ticks]", this.colour, this.thickness, this.fadeTicks);
	}
}
