package immersivelibrary.fog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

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
}
