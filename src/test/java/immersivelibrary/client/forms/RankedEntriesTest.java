package immersivelibrary.client.forms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import immersivelibrary.client.forms.RankedEntries.Entry;

/** The order player forms are asked in: rank, then registration; one per id; a form that throws is left out. */
public class RankedEntriesTest
{
	private static List<String> ids(RankedEntries<String> entries)
	{
		List<String> ids = new ArrayList<>();
		for (Entry<String> entry : entries.all())
			ids.add(entry.id);
		return ids;
	}

	@Test
	public void higherRanksComeFirstWhateverTheOrderRegistered()
	{
		RankedEntries<String> forms = new RankedEntries<>();
		forms.add("combat:dread_knight", PlayerForms.LOOK, "skeleton");
		forms.add("quest:werewolf", PlayerForms.CURSE, "beast");
		forms.add("combat:bat", PlayerForms.ABILITY, "bat");
		forms.add("quest:polymorph", PlayerForms.IMPOSED, "sheep");
		assertEquals("[quest:polymorph, quest:werewolf, combat:bat, combat:dread_knight]", ids(forms).toString());
	}

	@Test
	public void equalRanksKeepTheOrderRegistered()
	{
		RankedEntries<String> forms = new RankedEntries<>();
		forms.add("a", PlayerForms.LOOK, "a");
		forms.add("b", PlayerForms.CURSE, "b");
		forms.add("c", PlayerForms.LOOK, "c");
		forms.add("d", PlayerForms.CURSE, "d");
		assertEquals("[b, d, a, c]", ids(forms).toString());
	}

	@Test
	public void aSecondFormWithTheSameIdIsIgnored()
	{
		RankedEntries<String> forms = new RankedEntries<>();
		assertTrue(forms.add("quest:werewolf", PlayerForms.CURSE, "beast"));
		assertFalse(forms.add("quest:werewolf", PlayerForms.IMPOSED, "other"));
		assertEquals(1, forms.all().size());
		assertEquals("beast", forms.all().get(0).value);
	}

	@Test
	public void theFirstActiveFormWinsAndNoLowerOneIsAsked()
	{
		RankedEntries<String> forms = new RankedEntries<>();
		forms.add("skeleton", PlayerForms.LOOK, "skeleton");
		forms.add("sheep", PlayerForms.IMPOSED, "sheep");
		forms.add("beast", PlayerForms.CURSE, "beast");
		List<String> asked = new ArrayList<>();
		Entry<String> drawn = forms.first(form -> {
			asked.add(form);
			return !form.equals("sheep");
		}, "Player form");
		assertEquals("beast", drawn.id);
		assertEquals("[sheep, beast]", asked.toString());
	}

	@Test
	public void noActiveFormDrawsThePlayerAsThemselves()
	{
		RankedEntries<String> forms = new RankedEntries<>();
		forms.add("sheep", PlayerForms.IMPOSED, "sheep");
		assertNull(forms.first(form -> false, "Player form"));
		assertNull(new RankedEntries<String>().first(form -> true, "Player form"));
	}

	@Test
	public void aFormThatThrowsIsSkippedFromThenOn()
	{
		RankedEntries<String> forms = new RankedEntries<>();
		forms.add("broken", PlayerForms.IMPOSED, "broken");
		forms.add("beast", PlayerForms.CURSE, "beast");
		int[] asked = new int[1];
		Entry<String> drawn = forms.first(form -> {
			if ( form.equals("broken") )
			{
				asked[0]++;
				throw new IllegalStateException("test");
			}
			return true;
		}, "Player form");
		assertEquals("beast", drawn.id);
		forms.first(form -> {
			if ( form.equals("broken") ) asked[0]++;
			return true;
		}, "Player form");
		assertEquals(1, asked[0]);
		assertTrue(forms.all().get(0).broken);
	}
}
