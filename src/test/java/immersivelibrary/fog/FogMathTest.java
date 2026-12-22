package immersivelibrary.fog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import static org.junit.Assert.assertFalse;
import org.junit.Test;

public class FogMathTest
{
	@Test
	public void zeroThicknessLeavesVanillaAlone()
	{
		float[] r = FogMath.range(144.0F, 192.0F, 0.0F);
		assertEquals(144.0F, r[0], 1e-4F);
		assertEquals(192.0F, r[1], 1e-4F);
	}

	@Test
	public void fullThicknessIsAFewBlocks()
	{
		float[] r = FogMath.range(144.0F, 192.0F, 1.0F);
		assertEquals(FogMath.NEAREST_END, r[1], 1e-4F);
		assertEquals(FogMath.NEAREST_END * FogMath.NEAR_START_SHARE, r[0], 1e-4F);
	}

	@Test
	public void hauntingThicknessGivesAboutTwentyFiveBlocks()
	{
		// TQR's haunting aims at 15-25 blocks of sight: 0.9 at 12 chunks.
		float[] r = FogMath.range(144.0F, 192.0F, 0.9F);
		assertTrue(r[1] > 20.0F && r[1] < 28.0F);
	}

	@Test
	public void neverThinnerThanTheBase()
	{
		for (float t = 0.0F; t <= 1.0F; t += 0.05F)
		{
			// Sky pass (starts at 0), normal, a dimension's thick fog, and a very short view.
			float[][] bases = { { 0.0F, 192.0F }, { 144.0F, 192.0F }, { 9.6F, 96.0F }, { 3.0F, 4.0F } };
			for (float[] b : bases)
			{
				float[] r = FogMath.range(b[0], b[1], t);
				assertTrue(r[1] <= b[1] + 1e-4F);
				assertTrue(r[0] <= b[0] + 1e-4F);
				assertTrue(r[0] <= r[1]);
				assertTrue(r[0] >= 0.0F);
			}
		}
	}

	@Test
	public void thickerMeansNearer()
	{
		float last = Float.MAX_VALUE;
		for (float t = 0.0F; t <= 1.0F; t += 0.1F)
		{
			float end = FogMath.range(144.0F, 192.0F, t)[1];
			assertTrue(end <= last);
			last = end;
		}
	}

	@Test
	public void colourDimsWithDaylight()
	{
		assertEquals(0.8F, FogMath.channel(0.2F, 0.8F, 1.0F, 1.0F), 1e-4F);
		assertEquals(0.16F, FogMath.channel(0.0F, 0.8F, 0.2F, 1.0F), 1e-4F);
		assertEquals(0.5F, FogMath.channel(0.2F, 0.8F, 1.0F, 0.5F), 1e-4F);
		assertEquals(0.2F, FogMath.channel(0.2F, 0.8F, 1.0F, 0.0F), 1e-4F);
		assertEquals(0.0F, FogMath.channel(0.0F, 2.0F, Float.NaN, 1.0F), 1e-4F);
	}

	@Test
	public void exponentialRampMatchesToroQuestsHaunting()
	{
		// TQR's haunting at 12 chunks: linear to 48 blocks at 0.5, then EXP2 leaving 1/16 at 21 blocks at 1.
		assertEquals(192.0F, FogMath.exponentialEnd(192.0F, 0.0F, 21.0F), 1e-3F);
		assertEquals(120.0F, FogMath.exponentialEnd(192.0F, 0.25F, 21.0F), 1e-3F);
		assertEquals(48.0F, FogMath.exponentialEnd(192.0F, 0.5F, 21.0F), 1e-3F);
		assertEquals(21.0F, FogMath.exponentialEnd(192.0F, 1.0F, 21.0F), 1e-3F);
		// Short view distance: halfway is the view distance.
		assertEquals(32.0F, FogMath.exponentialEnd(32.0F, 0.5F, 21.0F), 1e-3F);
	}

	@Test
	public void linearHalfMeetsExponentialHalf()
	{
		FogMath.Shape before = FogMath.shape(144.0F, 192.0F, 0.0F, new float[] { 0.4999F }, new float[] { 21.0F });
		FogMath.Shape after = FogMath.shape(144.0F, 192.0F, 0.0F, new float[] { 0.5F }, new float[] { 21.0F });
		assertFalse(before.exponential);
		assertTrue(after.exponential);
		assertEquals(0.0F, before.start, 0.1F);
		assertEquals(48.0F, before.end, 0.1F);
		assertEquals(FogMath.EXP2_SIXTEENTH / 48.0F, after.density, 1e-5F);
		// Half visible at 24 blocks either way (linear 0-48; EXP2 at that density).
		double expHalf = Math.exp(-Math.pow(after.density * 24.0F, 2));
		assertEquals(0.5D, expHalf, 0.01D);
	}

	@Test
	public void thickestIsTheHauntingsDensity()
	{
		FogMath.Shape s = FogMath.shape(144.0F, 192.0F, 0.0F, new float[] { 1.0F }, new float[] { 21.0F });
		assertTrue(s.exponential);
		assertEquals(FogMath.EXP2_SIXTEENTH / 21.0F, s.density, 1e-5F);
		assertEquals(FogMath.EXP2_GONE / s.density, s.end, 1e-3F);
	}

	@Test
	public void noExponentialIsTheOldLinearRange()
	{
		float[] r = FogMath.range(144.0F, 192.0F, 0.7F);
		FogMath.Shape s = FogMath.shape(144.0F, 192.0F, 0.7F, new float[0], new float[0]);
		assertFalse(s.exponential);
		assertEquals(r[0], s.start, 0.0F);
		assertEquals(r[1], s.end, 0.0F);
	}

	@Test
	public void aThickLinearFogThickensExponentialFog()
	{
		// A horde's thick linear fog (6 blocks) under the haunting at its thickest: the density leaves 2% at the horde's end.
		FogMath.Shape s = FogMath.shape(144.0F, 192.0F, 1.0F, new float[] { 1.0F }, new float[] { 21.0F });
		assertTrue(s.exponential);
		assertEquals(FogMath.EXP2_GONE / FogMath.NEAREST_END, s.density, 1e-4F);
		// A thin one changes nothing.
		FogMath.Shape thin = FogMath.shape(144.0F, 192.0F, 0.2F, new float[] { 1.0F }, new float[] { 21.0F });
		assertEquals(FogMath.EXP2_SIXTEENTH / 21.0F, thin.density, 1e-5F);
	}

	@Test
	public void exponentialInItsLinearHalfMixesWithLinearFog()
	{
		FogMath.Shape s = FogMath.shape(144.0F, 192.0F, 0.95F, new float[] { 0.25F }, new float[] { 21.0F });
		assertFalse(s.exponential);
		assertEquals(FogMath.range(144.0F, 192.0F, 0.95F)[1], s.end, 1e-4F);
		// The exponential fog's start (144 halved at a quarter of its ramp) or the linear fog's, whichever is nearer.
		assertEquals(Math.min(FogMath.range(144.0F, 192.0F, 0.95F)[0], 72.0F), s.start, 1e-4F);
	}

	@Test
	public void lightFollowsTheSkyByDefault()
	{
		assertEquals(0.2F, FogMath.light(0.2F, 0.2F), 0.0F);
		assertEquals(0.63F, FogMath.light(0.63F, 0.2F), 0.0F);
		// The haunting's 0.3 by night.
		assertEquals(0.3F, FogMath.light(0.2F, 0.3F), 1e-6F);
		assertEquals(1.0F, FogMath.light(1.0F, 0.3F), 1e-6F);
	}

	@Test
	public void tintKeepsBrightness()
	{
		float[] rgb = { 0.5F, 0.5F, 0.5F };
		FogMath.tint(rgb, 0.95F, 0.72F, 1.25F, 1.0F);
		assertEquals(0.475F, rgb[0], 1e-5F);
		assertEquals(0.36F, rgb[1], 1e-5F);
		assertEquals(0.625F, rgb[2], 1e-5F);
		float[] dark = { 0.1F, 0.1F, 0.1F };
		FogMath.tint(dark, 0.95F, 0.72F, 1.25F, 0.0F);
		assertEquals(0.1F, dark[2], 0.0F);
	}
}
