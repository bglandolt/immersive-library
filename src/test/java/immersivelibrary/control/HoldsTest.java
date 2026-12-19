package immersivelibrary.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.ArrayList;

import org.junit.Test;

public class HoldsTest
{
	@Test
	public void aHoldLapsesWhenItsTicksRunOut()
	{
		Holds h = new Holds();
		assertTrue(h.hold("toroquest:pin", 3));
		assertTrue(h.isHeld());
		assertFalse(h.tick());
		assertFalse(h.tick());
		assertTrue(h.tick());
		assertFalse(h.isHeld());
		// Already free: nothing more to tell.
		assertFalse(h.tick());
	}

	@Test
	public void holdingAgainKeepsHolding()
	{
		Holds h = new Holds();
		assertTrue(h.hold("toroquest:pin", 2));
		for (int i = 0; i < 20; i++)
		{
			assertFalse(h.tick());
			// Held again: was not free, so no news.
			assertFalse(h.hold("toroquest:pin", 2));
		}
		assertTrue(h.isHeld());
	}

	@Test
	public void theLongerHoldWins()
	{
		Holds h = new Holds();
		h.hold("a:ice", 10);
		h.hold("a:ice", 2);
		for (int i = 0; i < 9; i++)
		{
			assertFalse(h.tick());
		}
		assertTrue(h.tick());
	}

	@Test
	public void freeOnlyWhenEveryHoldLetsGo()
	{
		Holds h = new Holds();
		assertTrue(h.hold("toroquest:swallow", 100));
		assertFalse(h.hold("toroquest:pin", 100));
		assertFalse(h.release("toroquest:swallow"));
		assertTrue(h.isHeld());
		assertTrue(h.has("toroquest:pin"));
		assertFalse(h.has("toroquest:swallow"));
		assertTrue(h.release("toroquest:pin"));
		assertFalse(h.isHeld());
		// Letting go of what doesn't hold changes nothing.
		assertFalse(h.release("toroquest:pin"));
	}

	@Test
	public void aShortHoldLapsesBeforeALongOne()
	{
		Holds h = new Holds();
		h.hold("a:short", 1);
		h.hold("a:long", 3);
		assertFalse(h.tick());
		assertEquals(new ArrayList<>(Arrays.asList("a:long")), new ArrayList<>(h.sources()));
		assertFalse(h.tick());
		assertTrue(h.tick());
	}

	@Test
	public void noTicksHoldsNothing()
	{
		Holds h = new Holds();
		assertFalse(h.hold("a:none", 0));
		assertFalse(h.isHeld());
	}

	@Test(expected = IllegalArgumentException.class)
	public void aHoldNeedsASource()
	{
		new Holds().hold("", 5);
	}
}
