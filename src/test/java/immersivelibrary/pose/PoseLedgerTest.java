package immersivelibrary.pose;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class PoseLedgerTest
{
	@Test
	public void lateComersGetWhatStillPlaysPartWay()
	{
		PoseLedger l = new PoseLedger();
		l.start(5, "combat:guard", 4, 0, 100L);
		l.start(5, "combat:swing", 2, 10, 100L);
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
		l.start(5, "combat:guard", 4, 0, 0L);
		l.start(6, "combat:swing", 2, 10, 0L);
		l.stop(5, "combat:guard");
		assertTrue(l.playing(5, 1L).isEmpty());
		l.sweep(20L, id -> true);
		assertTrue(l.isEmpty());
		l.start(7, "combat:guard", 4, 0, 0L);
		l.sweep(1L, id -> id != 7);
		assertTrue(l.isEmpty());
	}
}
