package immersivelibrary.forms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.function.Predicate;

import org.junit.Test;

public class FormGrantsTest
{
	private static final Predicate<String> ALL = form -> true;

	@Test
	public void highestPriorityIsTheBody()
	{
		FormGrants g = new FormGrants();
		g.give("toroquest:centaur", "bettercombat:keystone", 100);
		assertEquals("toroquest:centaur", g.body(ALL));
		g.give("toroquest:werewolf", "toroquest:curse", 200);
		assertEquals("toroquest:werewolf", g.body(ALL));
		g.give("toroquest:sheep", "toroquest:polymorph", 300);
		assertEquals("toroquest:sheep", g.body(ALL));
		g.take("toroquest:sheep", "toroquest:polymorph");
		assertEquals("toroquest:werewolf", g.body(ALL));
	}

	@Test
	public void levelFormsGoToTheOneGivenFirst()
	{
		FormGrants g = new FormGrants();
		g.give("a:first", "s", 200);
		g.give("a:second", "t", 200);
		assertEquals("a:first", g.body(ALL));
		// Given again at the same priority: no change, and it keeps its place.
		assertFalse(g.give("a:first", "s", 200));
		assertEquals("a:first", g.body(ALL));
	}

	@Test
	public void aFormNobodyDrawsIsNeverTheBody()
	{
		FormGrants g = new FormGrants();
		g.give("missing:form", "s", 300);
		g.give("a:drawn", "s", 100);
		assertEquals("a:drawn", g.body(form -> form.startsWith("a:")));
		assertEquals(100, g.highest(form -> form.startsWith("a:")));
		g.take("a:drawn", "s");
		assertNull(g.body(form -> form.startsWith("a:")));
		assertEquals(Integer.MIN_VALUE, g.highest(form -> form.startsWith("a:")));
	}

	@Test
	public void eachSourceGivesAndTakesItsOwn()
	{
		FormGrants g = new FormGrants();
		assertTrue(g.give("a:form", "one", 100));
		assertTrue(g.give("a:form", "two", 100));
		assertTrue(g.take("a:form", "one"));
		assertEquals("a:form", g.body(ALL));
		assertTrue(g.has("a:form", "two"));
		assertFalse(g.take("a:form", "one"));
		assertTrue(g.give("b:form", "two", 50));
		assertTrue(g.takeAll("two"));
		assertTrue(g.isEmpty());
	}

	@Test
	public void aNewPriorityReplacesTheOld()
	{
		FormGrants g = new FormGrants();
		g.give("a:low", "s", 100);
		g.give("a:other", "t", 150);
		assertTrue(g.give("a:low", "s", 200));
		assertEquals("a:low", g.body(ALL));
		assertEquals(2, g.grants().size());
	}

	@Test
	public void theClientsCopyPicksTheSameBody()
	{
		FormGrants g = FormGrants.of(Arrays.asList("a:x", "a:y", "a:z"), Arrays.asList(100, 300, 300), Arrays.asList(1.0F, 2.0F, 3.0F));
		assertEquals("a:y", g.body(ALL));
		assertEquals(300, g.highest(ALL));
		assertEquals(2.0F, g.value("a:y", 1.0F), 0.0F);
	}

	@Test
	public void aValueIsTheHighestGrants()
	{
		FormGrants g = new FormGrants();
		assertEquals(1.0F, g.value("a:giant", 1.0F), 0.0F);
		assertTrue(g.give("a:giant", "low", 100, 1.2F));
		assertTrue(g.give("a:giant", "high", 200, 1.5F));
		assertTrue(g.give("a:giant", "level", 200, 1.9F));
		assertEquals(1.5F, g.value("a:giant", 1.0F), 0.0F);
		assertFalse(g.give("a:giant", "low", 100, 1.2F));
		assertTrue(g.give("a:giant", "low", 100, 1.3F));
		assertTrue(g.take("a:giant", "high"));
		assertEquals(1.9F, g.value("a:giant", 1.0F), 0.0F);
	}

	@Test
	public void attachmentsAreNeverTheBody()
	{
		FormGrants g = new FormGrants();
		g.give("a:ears", "keystone", 0);
		g.give("a:wings", "keystone", 0);
		g.give("a:giant", "keystone", 100);
		assertEquals("a:giant", g.body(form -> form.equals("a:giant")));
		assertEquals(null, new FormGrants().body(form -> false));
		assertTrue(g.has("a:ears"));
		assertTrue(g.has("a:wings"));
		assertTrue(g.takeAll("keystone"));
		assertFalse(g.has("a:ears"));
	}
}
