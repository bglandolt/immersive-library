package immersivelibrary.pose;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import immersivelibrary.pose.PoseStore.Result;

/** The rules for poses that meet on one entity: parts, priority, interruption, blending, cleanup. */
public class PoseRulesTest
{
	private static final float E = 1e-4F;
	private static final String SWING = "combat:swing", SHIELD = "combat:shield", STAGGER = "other:stagger", TALK = "town:talk";

	@Test
	public void posesOnOtherPartsPlayTogether()
	{
		PoseStore s = new PoseStore();
		assertEquals(Result.STARTED, s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 0, 0, 0));
		assertEquals(Result.STARTED, s.start(1, SHIELD, PoseParts.LEFT_ARM, 200, 0, 0, 0));
		assertTrue(s.isPlaying(1, SWING));
		assertTrue(s.isPlaying(1, SHIELD));
	}

	@Test
	public void higherPriorityOnASharedPartBlocksAStart()
	{
		PoseStore s = new PoseStore();
		s.start(1, STAGGER, PoseParts.WHOLE, 300, 0, 0, 0);
		assertEquals(Result.BLOCKED, s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 0, 0, 0));
		assertFalse(s.isPlaying(1, SWING));
		assertTrue(s.isPlaying(1, STAGGER));
	}

	@Test
	public void sameOrLowerPriorityIsInterruptedWhicheverModOwnsIt()
	{
		PoseStore s = new PoseStore();
		s.start(1, TALK, PoseParts.UPPER, 100, 0, 0, 0);
		assertEquals(Result.STARTED, s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 0, 0, 0));
		assertFalse(s.isPlaying(1, TALK));
		// Equal priority: the newest start wins.
		assertEquals(Result.STARTED, s.start(1, SHIELD, PoseParts.ARMS, 200, 0, 0, 0));
		assertFalse(s.isPlaying(1, SWING));
		assertTrue(s.isPlaying(1, SHIELD));
	}

	@Test
	public void aFadingPoseNeverBlocks()
	{
		PoseStore s = new PoseStore();
		s.start(1, STAGGER, PoseParts.WHOLE, 300, 0, 0, 0);
		s.stop(1, STAGGER, 10);
		assertEquals(Result.STARTED, s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 5, 0, 0));
	}

	@Test
	public void crossFadeKeepsEveryPartAtOneOrLess()
	{
		PoseStore s = new PoseStore();
		s.start(1, TALK, PoseParts.UPPER, 100, 0, 0, 0);
		s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 4, 0, 0);
		for (int t = 0; t < 6; t++)
		{
			assertTrue(s.partWeight(1, PoseParts.RIGHT_ARM) <= 1.0F + E);
			assertTrue(s.partWeight(1, PoseParts.HEAD) <= 1.0F + E);
			s.tick();
		}
		assertEquals(1.0F, s.weight(1, SWING, 1.0F), E);
		assertEquals(0.0F, s.weight(1, TALK, 1.0F), E);
		// The talk pose faded out on every part, its head too: it was stopped, not cut to its arm.
		assertEquals(0.0F, s.partWeight(1, PoseParts.HEAD), E);
	}

	@Test
	public void restartPartWayStillCrossFadesToOne()
	{
		PoseStore s = new PoseStore();
		s.start(1, SWING, PoseParts.ARMS, 200, 0, 0, 0);
		s.start(1, SHIELD, PoseParts.ARMS, 200, 10, 0, 0); // swing fades out over 10
		for (int t = 0; t < 4; t++)
		{
			s.tick();
		}
		s.start(1, SWING, PoseParts.ARMS, 200, 10, 0, 0); // back to the swing, from 0.4
		for (int t = 0; t < 12; t++)
		{
			assertTrue("tick " + t, s.partWeight(1, PoseParts.ARMS) <= 1.0F + E);
			s.tick();
		}
		assertEquals(1.0F, s.weight(1, SWING, 1.0F), E);
		assertEquals(0.0F, s.weight(1, SHIELD, 1.0F), E);
	}

	@Test
	public void atOnceInterruptionDropsTheOther()
	{
		PoseStore s = new PoseStore();
		s.start(1, TALK, PoseParts.UPPER, 100, 0, 0, 0);
		s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 0, 0, 0);
		assertEquals(0.0F, s.weight(1, TALK, 0.0F), E);
		assertEquals(1.0F, s.partWeight(1, PoseParts.RIGHT_ARM), E);
	}

	@Test
	public void aLongestHoldStopsByItselfFadingAsItCame()
	{
		PoseStore s = new PoseStore();
		s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 2, 5, 0);
		for (int t = 0; t < 5; t++)
		{
			s.tick();
		}
		assertFalse(s.isPlaying(1, SWING));
		assertEquals(0.5F, s.weight(1, SWING, 1.0F), E);
		s.tick();
		assertEquals(0, s.size());
	}

	@Test
	public void aLateComerStartsPartWayThrough()
	{
		PoseStore s = new PoseStore();
		s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 4, 0, 7);
		assertEquals(1.0F, s.weight(1, SWING, 0.0F), E);
		assertEquals(7.0F, s.ticks(1, SWING, 0.0F), E);
	}

	/* Joining part way through the fade in, a client starts where the others are, not from nothing. */
	@Test
	public void aLateComerStartsPartWayThroughTheFadeIn()
	{
		PoseStore s = new PoseStore();
		s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 8, 0, 2);
		assertEquals(0.25F, s.weight(1, SWING, 0.0F), E);
		s.tick();
		assertEquals(0.375F, s.weight(1, SWING, 1.0F), E);
	}

	/* A pose started again while fading out goes on from where it is, whatever ticks it is told it has played. */
	@Test
	public void aRestartKeepsItsWeight()
	{
		PoseStore s = new PoseStore();
		s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 0, 0, 0);
		s.stop(1, SWING, 4);
		s.tick();
		s.start(1, SWING, PoseParts.RIGHT_ARM, 200, 8, 0, 2);
		assertEquals(0.75F, s.weight(1, SWING, 1.0F), E);
	}

	@Test
	public void badPartsAreRefused()
	{
		PoseStore s = new PoseStore();
		assertEquals(Result.REFUSED, s.start(1, SWING, 0, 200, 0, 0, 0));
		assertEquals(Result.REFUSED, s.start(1, SWING, 1 << 9, 200, 0, 0, 0));
		assertEquals(Result.KEPT, startTwice(s));
	}

	private static Result startTwice(PoseStore s)
	{
		s.start(2, SWING, PoseParts.RIGHT_ARM, 200, 0, 0, 0);
		return s.start(2, SWING, PoseParts.RIGHT_ARM, 200, 0, 0, 0);
	}
}
