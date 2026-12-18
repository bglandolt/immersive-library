package immersivelibrary.pose;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PoseNamesTest
{
	@Test
	public void names()
	{
		assertTrue(PoseNames.validName("parry"));
		assertTrue(PoseNames.validName("shield_bash2"));
		assertFalse(PoseNames.validName("Parry"));
		assertFalse(PoseNames.validName("2parry"));
		assertFalse(PoseNames.validName("mod:parry"));
		assertFalse(PoseNames.validName("parry_ticks"));
		assertFalse(PoseNames.validName(""));
		assertFalse(PoseNames.validName(null));
		assertFalse(PoseNames.validName("abcdefghijklmnopqrstuvwxyzabcdefg"));
	}

	@Test
	public void modIds()
	{
		assertTrue(PoseNames.validModId("bettercombat"));
		assertTrue(PoseNames.validModId("toroquest"));
		assertFalse(PoseNames.validModId("Better Combat"));
		assertFalse(PoseNames.validModId(""));
		assertEquals("bettercombat:parry", PoseNames.key("bettercombat", "parry"));
	}
}
