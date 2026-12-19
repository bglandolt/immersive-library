package immersivelibrary.pose;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class PoseLedgerTest
{
	private static final int ACTION = 200;
	private static final int REACTION = 300;

	@Test
	public void lateComersGetWhatStillPlaysPartWay()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "combat:guard", PoseParts.LEGS, ACTION, 4, 0, 100L);
		l.start(5, "combat:swing", PoseParts.ARMS, ACTION, 2, 10, 100L);
		List<PoseLedger.Held> at105 = l.playing(5, 105L);
		assertEquals(2, at105.size());
		assertEquals(5, at105.get(0).playedAt(105L));
		// The swing's longest hold has passed by 110.
		List<PoseLedger.Held> at110 = l.playing(5, 110L);
		assertEquals(1, at110.size());
		assertEquals("combat:guard", at110.get(0).key);
	}

	@Test
	public void stoppedAndGoneAreForgotten()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "combat:guard", PoseParts.WHOLE, ACTION, 4, 0, 0L);
		l.start(6, "combat:swing", PoseParts.WHOLE, ACTION, 2, 10, 0L);
		l.stop(5, "combat:guard");
		assertTrue(l.playing(5, 1L).isEmpty());
		l.sweep(20L, id -> true);
		assertTrue(l.isEmpty());
		l.start(7, "combat:guard", PoseParts.WHOLE, ACTION, 4, 0, 0L);
		l.sweep(1L, id -> id != 7);
		assertTrue(l.isEmpty());
	}

	/* Every client drops a pose another interrupts; a late comer must not be sent it once the interrupting one is over. */
	@Test
	public void anInterruptedPoseIsNotSentToLateComers()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "tq:held_up", PoseParts.UPPER, ACTION, 0, 0, 0L);
		l.start(5, "tq:stagger", PoseParts.ARMS, REACTION, 0, 20, 10L);
		assertEquals(1, l.playing(5, 15L).size());
		assertEquals("tq:stagger", l.playing(5, 15L).get(0).key);
		// The stagger has ended; the interrupted pose doesn't come back for anyone.
		assertTrue(l.playing(5, 40L).isEmpty());
	}

	/* Every client turns away a pose blocked by a higher priority; it isn't noted for late comers either. */
	@Test
	public void aBlockedPoseIsNotNoted()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "tq:stagger", PoseParts.ARMS, REACTION, 0, 20, 0L);
		assertFalse(l.start(5, "combat:swing", PoseParts.RIGHT_ARM, ACTION, 0, 0, 5L));
		assertTrue(l.playing(5, 30L).isEmpty());
		// Once the stagger is over, the swing starts.
		assertTrue(l.start(5, "combat:swing", PoseParts.RIGHT_ARM, ACTION, 0, 0, 30L));
		assertEquals("combat:swing", l.playing(5, 31L).get(0).key);
	}

	/* Started again while it plays, a client keeps it as it is, its clock running; the note keeps the first start. */
	@Test
	public void startingAgainWhilePlayingKeepsItsClock()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "combat:parry", PoseParts.UPPER, ACTION, 2, 40, 0L);
		assertTrue(l.start(5, "combat:parry", PoseParts.UPPER, ACTION, 2, 40, 30L));
		assertEquals(35, l.playing(5, 35L).get(0).playedAt(35L));
		assertTrue(l.playing(5, 40L).isEmpty());
		// Over, it starts afresh.
		assertTrue(l.start(5, "combat:parry", PoseParts.UPPER, ACTION, 2, 40, 50L));
		assertEquals(5, l.playing(5, 55L).get(0).playedAt(55L));
	}

	@Test
	public void differentPartsPlayTogether()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "tq:stagger", PoseParts.ARMS, REACTION, 0, 0, 0L);
		assertTrue(l.start(5, "combat:run", PoseParts.LEGS, ACTION, 0, 0, 1L));
		assertEquals(2, l.playing(5, 2L).size());
	}

	@Test
	public void forgetDropsOneEntity()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "tq:held_up", PoseParts.UPPER, ACTION, 0, 0, 0L);
		l.start(6, "tq:held_up", PoseParts.UPPER, ACTION, 0, 0, 0L);
		l.forget(5);
		assertTrue(l.playing(5, 1L).isEmpty());
		assertEquals(1, l.playing(6, 1L).size());
	}
}
