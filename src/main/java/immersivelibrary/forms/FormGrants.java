package immersivelibrary.forms;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import javax.annotation.Nullable;

/**
 * The forms one player has been given, each by a source (a keystone, a curse, a spell) at a priority, and which of them
 * is the player's body: the highest priority among the forms some mod draws, the one given first when two are level.
 * Plain Java, so the rules are tested without Minecraft.
 */
public final class FormGrants
{
	/** One form given by one source. */
	public static final class Grant
	{
		public final String form;
		public final String source;
		public final int priority;

		Grant(String form, String source, int priority)
		{
			this.form = form;
			this.source = source;
			this.priority = priority;
		}
	}

	/* In the order given; a source giving the same form again keeps its place */
	private final List<Grant> grants = new ArrayList<>();

	/** Gives the form from this source at this priority. Whether anything changed. */
	public boolean give(String form, String source, int priority)
	{
		for (int i = 0; i < this.grants.size(); i++)
		{
			Grant grant = this.grants.get(i);
			if (grant.form.equals(form) && grant.source.equals(source))
			{
				if (grant.priority == priority)
				{
					return false;
				}
				this.grants.set(i, new Grant(form, source, priority));
				return true;
			}
		}
		this.grants.add(new Grant(form, source, priority));
		return true;
	}

	/** Takes the form this source gave. Whether anything changed. */
	public boolean take(String form, String source)
	{
		return this.grants.removeIf(grant -> grant.form.equals(form) && grant.source.equals(source));
	}

	/** Takes every form this source gave. Whether anything changed. */
	public boolean takeAll(String source)
	{
		return this.grants.removeIf(grant -> grant.source.equals(source));
	}

	/** Whether this source has given this form. */
	public boolean has(String form, String source)
	{
		for (Grant grant : this.grants)
		{
			if (grant.form.equals(form) && grant.source.equals(source))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * The body: the form with the highest priority among those {@code drawn} (declared by a mod that draws it), the one
	 * given first when two are level; null when none is, and the player is drawn as themselves.
	 */
	@Nullable
	public String body(Predicate<String> drawn)
	{
		Grant best = null;
		for (Grant grant : this.grants)
		{
			if (drawn.test(grant.form) && (best == null || grant.priority > best.priority))
			{
				best = grant;
			}
		}
		return best == null ? null : best.form;
	}

	/** The highest priority among the forms {@code drawn}, or {@link Integer#MIN_VALUE} for none. */
	public int highest(Predicate<String> drawn)
	{
		int highest = Integer.MIN_VALUE;
		for (Grant grant : this.grants)
		{
			if (drawn.test(grant.form))
			{
				highest = Math.max(highest, grant.priority);
			}
		}
		return highest;
	}

	public boolean isEmpty()
	{
		return this.grants.isEmpty();
	}

	/** Every grant, in the order given. */
	public List<Grant> grants()
	{
		return Collections.unmodifiableList(this.grants);
	}

	/** The same grants, as a client is told them (the sources are the server's business: each is sent as its form). */
	public static FormGrants of(List<String> forms, List<Integer> priorities)
	{
		FormGrants grants = new FormGrants();
		for (int i = 0; i < forms.size() && i < priorities.size(); i++)
		{
			grants.grants.add(new Grant(forms.get(i), "#" + i, priorities.get(i)));
		}
		return grants;
	}
}
