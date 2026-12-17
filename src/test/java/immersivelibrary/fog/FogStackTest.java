package immersivelibrary.fog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import immersivelibrary.api.Fog;

public class FogStackTest
{
	private static void ticks(FogStack s, int n)
	{
		for (int i = 0; i < n; i++)
		{
			s.tick();
		}
	}

	@Test
	public void emptyMixesToNothing()
	{
		FogStack s = new FogStack();
		assertNull(s.mix(0.5F));
		s.request("a:b", Fog.of(0x808080, 0.5F, 10));
		// Asked for but not yet ticked: nothing shows yet.
		assertNull(s.mix(1.0F));
	}

	@Test
	public void fadesInOverItsTime()
	{
		FogStack s = new FogStack();
		s.request("a:b", Fog.of(0x808080, 0.8F, 10));
		ticks(s, 5);
		assertEquals(0.4F, s.mix(1.0F).thickness, 1e-4F);
		ticks(s, 5);
		assertEquals(0.8F, s.mix(1.0F).thickness, 1e-4F);
		ticks(s, 50);
		assertEquals(0.8F, s.mix(1.0F).thickness, 1e-4F);
		assertEquals(1.0F, s.mix(1.0F).colourAmount, 1e-4F);
	}

	@Test
	public void partialTicksBlend()
	{
		FogStack s = new FogStack();
		s.request("a:b", Fog.of(0x808080, 1.0F, 10));
		ticks(s, 1);
		assertEquals(0.05F, s.mix(0.5F).thickness, 1e-4F);
		assertEquals(0.1F, s.mix(1.0F).thickness, 1e-4F);
	}

	@Test
	public void zeroFadeIsInstant()
	{
		FogStack s = new FogStack();
		s.request("a:b", Fog.of(0x808080, 0.6F, 0));
		ticks(s, 1);
		assertEquals(0.6F, s.mix(1.0F).thickness, 1e-4F);
		s.release("a:b", 0);
		assertFalse(s.has("a:b"));
		assertNull(s.mix(1.0F));
	}

	@Test
	public void releaseFadesOutThenDrops()
	{
		FogStack s = new FogStack();
		s.request("a:b", Fog.of(0x808080, 1.0F, 4));
		ticks(s, 4);
		s.release("a:b", -1);
		ticks(s, 2);
		assertEquals(0.5F, s.mix(1.0F).thickness, 1e-4F);
		ticks(s, 2);
		assertTrue(s.has("a:b"));
		ticks(s, 1);
		assertFalse(s.has("a:b"));
		assertTrue(s.isEmpty());
	}

	@Test
	public void askingAgainKeepsHowFarItHadFaded()
	{
		FogStack s = new FogStack();
		s.request("a:b", Fog.of(0x808080, 1.0F, 10));
		ticks(s, 10);
		s.release("a:b", 10);
		ticks(s, 5);
		s.request("a:b", Fog.of(0x808080, 1.0F, 10));
		ticks(s, 1);
		assertEquals(0.6F, s.mix(1.0F).thickness, 1e-4F);
	}

	@Test
	public void sourcesMixThickestWinsColoursAverage()
	{
		FogStack s = new FogStack();
		s.request("a:red", Fog.of(0xFF0000, 0.5F, 0));
		s.request("b:blue", Fog.of(0x0000FF, 0.5F, 0));
		ticks(s, 1);
		FogStack.Mix m = s.mix(1.0F);
		assertEquals(0.5F, m.thickness, 1e-4F);
		assertEquals(0.5F, m.red, 1e-4F);
		assertEquals(0.0F, m.green, 1e-4F);
		assertEquals(0.5F, m.blue, 1e-4F);

		// Releasing one leaves the other untouched.
		s.release("a:red", 0);
		m = s.mix(1.0F);
		assertEquals(0.0F, m.red, 1e-4F);
		assertEquals(1.0F, m.blue, 1e-4F);
	}

	@Test
	public void thickerFogWeighsMoreInTheColour()
	{
		FogStack s = new FogStack();
		s.request("a:red", Fog.of(0xFF0000, 0.9F, 0));
		s.request("b:blue", Fog.of(0x0000FF, 0.1F, 0));
		ticks(s, 1);
		FogStack.Mix m = s.mix(1.0F);
		assertEquals(0.9F, m.thickness, 1e-4F);
		assertEquals(0.9F, m.red, 1e-4F);
		assertEquals(0.1F, m.blue, 1e-4F);
	}

	@Test
	public void colourOnlyFogStillTints()
	{
		FogStack s = new FogStack();
		s.request("a:tint", Fog.of(0x00FF00, 0.0F, 0));
		ticks(s, 1);
		FogStack.Mix m = s.mix(1.0F);
		assertNotNull(m);
		assertEquals(0.0F, m.thickness, 0.0F);
		assertEquals(1.0F, m.colourAmount, 1e-4F);
		assertEquals(1.0F, m.green, 1e-4F);
	}

	@Test
	public void refusesBadIdsAndTooMany()
	{
		FogStack s = new FogStack();
		Fog f = Fog.of(0, 0.5F, 0);
		assertFalse(s.request(null, f));
		assertFalse(s.request("", f));
		assertFalse(s.request(new String(new char[65]).replace('\0', 'x'), f));
		assertFalse(s.request("a:b", null));
		for (int i = 0; i < FogStack.MAX_SOURCES; i++)
		{
			assertTrue(s.request("m:" + i, f));
		}
		assertFalse(s.request("m:extra", f));
		// An existing source may still change its fog.
		assertTrue(s.request("m:0", Fog.of(0, 0.9F, 0)));
		assertEquals(FogStack.MAX_SOURCES, s.size());
	}

	@Test
	public void releasingUnknownSourceDoesNothing()
	{
		FogStack s = new FogStack();
		s.release("x:y", 10);
		s.release(null, 10);
		assertTrue(s.isEmpty());
	}

	@Test
	public void clearTakesEverything()
	{
		FogStack s = new FogStack();
		s.request("a:b", Fog.of(0, 0.5F, 0));
		s.request("c:d", Fog.of(0, 0.5F, 0));
		s.clear();
		assertTrue(s.isEmpty());
		assertNull(s.mix(1.0F));
	}
}
