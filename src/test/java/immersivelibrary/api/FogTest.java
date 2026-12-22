package immersivelibrary.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import org.junit.Test;

public class FogTest
{
	@Test
	public void clampsThicknessAndFade()
	{
		Fog f = Fog.of(0x123456, 3.0F, -5);
		assertEquals(1.0F, f.thickness(), 0.0F);
		assertEquals(0, f.fadeTicks());
		assertEquals(0.0F, Fog.of(0, -1.0F, 10).thickness(), 0.0F);
		assertEquals(0.0F, Fog.of(0, Float.NaN, 10).thickness(), 0.0F);
		assertEquals(Fog.MAX_FADE_TICKS, Fog.of(0, 0.5F, 99999).fadeTicks());
	}

	@Test
	public void channelsFromColour()
	{
		Fog f = Fog.of(0xFF8000, 0.5F, 20);
		assertEquals(1.0F, f.red(), 1e-6F);
		assertEquals(128 / 255.0F, f.green(), 1e-6F);
		assertEquals(0.0F, f.blue(), 1e-6F);
		assertEquals(0xFFFFFF, Fog.of(0xFFFFFFFF, 0.5F, 20).colour());
	}

	@Test
	public void parsesColours()
	{
		assertEquals(0x8a9a7b, Fog.parseColour("#8a9a7b"));
		assertEquals(0x8A9A7B, Fog.parseColour(" 8A9A7B "));
		assertEquals(0x353638, Fog.parseColour("0x353638"));
		for (String bad : new String[] { null, "", "#fff", "#12345g", "red", "#1234567" })
		{
			try
			{
				Fog.parseColour(bad);
				fail("should refuse " + bad);
			}
			catch (IllegalArgumentException expected)
			{
			}
		}
	}

	@Test
	public void equality()
	{
		assertEquals(Fog.of(0x101010, 0.5F, 40), Fog.of(0x101010, 0.5F, 40));
		assertEquals(Fog.of(0x101010, 0.5F, 40).hashCode(), Fog.of(0x101010, 0.5F, 40).hashCode());
	}

	@Test
	public void plainFogStaysPlain()
	{
		Fog f = Fog.of(0x101010, 0.5F, 40);
		assertTrue(f.isPlain());
		assertEquals(Fog.Kind.LINEAR, f.kind());
		assertEquals(1.0F, f.colourShare(), 0.0F);
		assertEquals(Fog.DEFAULT_NIGHT_SHARE, f.nightShare(), 0.0F);
		assertFalse(f.withNightShare(0.3F).isPlain());
	}

	@Test
	public void exponentialColourFollowsThickness()
	{
		Fog f = Fog.exponential(0x353638, 0.6F, 240);
		assertTrue(f.isExponential());
		assertEquals(0.6F, f.colourShare(), 1e-6F);
		assertEquals(Fog.DEFAULT_THICKEST_SIGHT, f.thickestSight(), 0.0F);
		assertEquals(0.3F, f.withThickness(0.3F).colourShare(), 1e-6F);
		assertEquals(0.5F, f.withColourShare(0.5F).withThickness(0.3F).colourShare(), 1e-6F);
		assertEquals(Fog.MIN_THICKEST_SIGHT, f.withThickestSight(1.0F).thickestSight(), 0.0F);
		assertNotEquals(f, Fog.of(0x353638, 0.6F, 240));
	}

	@Test
	public void tintHasNoThickness()
	{
		Fog t = Fog.tint(0.95F, 0.72F, 1.25F, 0.45F, 40);
		assertTrue(t.isTint());
		assertEquals(0.0F, t.thickness(), 0.0F);
		assertEquals(1.25F, t.tintBlue(), 1e-6F);
		assertEquals(0.45F, t.colourShare(), 1e-6F);
		assertEquals(Fog.MAX_TINT, Fog.tint(5.0F, 1.0F, 1.0F, 1.0F, 0).tintRed(), 0.0F);
		assertEquals(t, Fog.fromParts(t.kind(), t.colour(), t.thickness(), t.fadeTicks(), t.thickestSight(), t.colourShare(), t.nightShare(),
				t.tintRed(), t.tintGreen(), t.tintBlue()));
	}
}
