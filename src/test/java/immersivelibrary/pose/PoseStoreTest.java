package immersivelibrary.pose;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PoseStoreTest
{
	private static final String K = "mymod:lunge";
	private static final float E = 1e-5F;

	/** A whole-body pose at one priority, held until stopped: the rules for meeting poses are in PoseRulesTest. */
	private static boolean start(PoseStore s, int id, String key, int fade)
	{
		return s.start(id, key, PoseParts.WHOLE, 200, fade, 0, 0).playing();
	}

	@Test
	public void fadesInOverItsTicksAndBlendsBetweenTicks()
	{
		PoseStore s = new PoseStore();
		assertTrue(start(s, 1, K, 4));
		assertEquals(0.0F, s.weight(1, K, 1.0F), E);
		s.tick();
		assertEquals(0.25F, s.weight(1, K, 1.0F), E);
		assertEquals(0.125F, s.weight(1, K, 0.5F), E);
		s.tick();
		s.tick();
		s.tick();
		assertEquals(1.0F, s.weight(1, K, 1.0F), E);
		s.tick();
		assertEquals(1.0F, s.weight(1, K, 0.3F), E);
	}

	@Test
	public void zeroFadeIsAtOnce()
	{
		PoseStore s = new PoseStore();
		start(s, 1, K, 0);
		assertEquals(1.0F, s.weight(1, K, 0.0F), E);
		s.stop(1, K, 0);
		assertEquals(0.0F, s.weight(1, K, 0.0F), E);
		assertEquals(0, s.size());
	}

	@Test
	public void fadesOutAndIsDropped()
	{
		PoseStore s = new PoseStore();
		start(s, 1, K, 0);
		s.stop(1, K, 2);
		assertFalse(s.isPlaying(1, K));
		s.tick();
		assertEquals(0.5F, s.weight(1, K, 1.0F), E);
		s.tick();
		assertEquals(0, s.size());
		assertEquals(0.0F, s.weight(1, K, 1.0F), E);
	}

	@Test
	public void clockCountsFromStartAndRestartsAfterAStop()
	{
		PoseStore s = new PoseStore();
		start(s, 1, K, 2);
		s.tick();
		s.tick();
		assertEquals(2.5F, s.ticks(1, K, 0.5F), E);
		start(s, 1, K, 2); // still playing: kept
		assertEquals(2.0F, s.ticks(1, K, 0.0F), E);
		s.stop(1, K, 10);
		s.tick();
		start(s, 1, K, 2); // fading out: plays again from its first tick
		assertEquals(0.0F, s.ticks(1, K, 0.0F), E);
		assertTrue(s.isPlaying(1, K));
	}

	@Test
	public void restartWhileFadingOutKeepsItsWeight()
	{
		PoseStore s = new PoseStore();
		start(s, 1, K, 0);
		s.stop(1, K, 4);
		s.tick();
		start(s, 1, K, 4);
		assertEquals(0.75F, s.weight(1, K, 1.0F), E);
		s.tick();
		assertEquals(1.0F, s.weight(1, K, 1.0F), E);
	}

	@Test
	public void entitiesAndPosesAreSeparate()
	{
		PoseStore s = new PoseStore();
		start(s, 1, K, 0);
		start(s, 2, "mymod:bow", 0);
		assertEquals(1.0F, s.weight(1, K, 0.0F), E);
		assertEquals(0.0F, s.weight(2, K, 0.0F), E);
		assertEquals(0.0F, s.weight(1, "mymod:bow", 0.0F), E);
		s.forget(1);
		assertEquals(1, s.size());
	}

	@Test
	public void retainDropsGoneEntities()
	{
		PoseStore s = new PoseStore();
		start(s, 1, K, 0);
		start(s, 2, K, 0);
		s.retain(id -> id == 2);
		assertEquals(0.0F, s.weight(1, K, 0.0F), E);
		assertEquals(1.0F, s.weight(2, K, 0.0F), E);
	}

	@Test
	public void capsTurnAwayMore()
	{
		PoseStore s = new PoseStore();
		// Whole-body poses fading in over 10 ticks: each interrupts the last, which is still fading out, so all are held.
		for (int i = 0; i < PoseStore.MAX_POSES_PER_ENTITY; i++)
		{
			assertTrue(start(s, 1, "mymod:p" + i, 10));
		}
		assertFalse(start(s, 1, "mymod:extra", 10));
		for (int i = 2; i <= PoseStore.MAX_ENTITIES; i++)
		{
			assertTrue(start(s, i, K, 0));
		}
		assertFalse(start(s, PoseStore.MAX_ENTITIES + 1, K, 0));
		assertFalse(start(s, 1, null, 0));
	}

	@Test
	public void longFadesAreCutAndPartialIsClamped()
	{
		PoseStore s = new PoseStore();
		start(s, 1, K, 100000);
		for (int i = 0; i < PoseStore.MAX_FADE_TICKS; i++)
		{
			s.tick();
		}
		assertEquals(1.0F, s.weight(1, K, 5.0F), E);
		s.stop(1, "mymod:other", 3); // a pose it isn't in: nothing happens
		assertTrue(s.isPlaying(1, K));
	}
}
