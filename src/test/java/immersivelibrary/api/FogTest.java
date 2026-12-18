package immersivelibrary.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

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
}
