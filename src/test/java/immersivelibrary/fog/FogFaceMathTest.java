package immersivelibrary.fog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FogFaceMathTest
{
	private static final float E = 1e-4F;

	@Test
	public void fullOnlyMidLifeNearInThickFog()
	{
		assertEquals(0.5F, FogFaceMath.alpha(0.5F, 1.0F, 100, 200, 0.25F, 0.3F, 10.0D, 20.0D, 11.0D, -1, 30), E);
		// Born, gone, too far, no fog: nothing.
		assertEquals(0.0F, FogFaceMath.alpha(0.5F, 1.0F, 0, 200, 0.25F, 0.3F, 10.0D, 20.0D, 11.0D, -1, 30), E);
		assertEquals(0.0F, FogFaceMath.alpha(0.5F, 1.0F, 200, 200, 0.25F, 0.3F, 10.0D, 20.0D, 11.0D, -1, 30), E);
		assertEquals(0.0F, FogFaceMath.alpha(0.5F, 1.0F, 100, 200, 0.25F, 0.3F, 25.0D, 20.0D, 11.0D, -1, 30), E);
		assertEquals(0.0F, FogFaceMath.alpha(0.5F, 0.0F, 100, 200, 0.25F, 0.3F, 10.0D, 20.0D, 11.0D, -1, 30), E);
	}

	@Test
	public void dissolvesOverItsTicks()
	{
		float half = FogFaceMath.alpha(1.0F, 1.0F, 100, 200, 0.25F, 0.3F, 10.0D, 20.0D, 11.0D, 15, 30);
		assertEquals(0.5F, half, E);
		assertEquals(0.0F, FogFaceMath.alpha(1.0F, 1.0F, 100, 200, 0.25F, 0.3F, 10.0D, 20.0D, 11.0D, 30, 30), E);
	}

	@Test
	public void lookedAtWithinTheAngleOnly()
	{
		assertTrue(FogFaceMath.lookedAt(0, 0, 1, 0.1, 0, 5, 10.0F));
		assertFalse(FogFaceMath.lookedAt(0, 0, 1, 5, 0, 5, 10.0F));
		assertFalse(FogFaceMath.lookedAt(0, 0, 1, 0, 0, 5, 0.0F));
	}
}
