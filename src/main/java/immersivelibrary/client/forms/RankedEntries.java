package immersivelibrary.client.forms;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import immersivelibrary.ImmersiveLibrary;

/**
 * Entries kept highest rank first, equal ranks in the order registered, one per id: the order PlayerForms asks its forms
 * and moves in. An entry that throws is logged once and skipped from then on, so one mod's mistake costs only its own
 * look. Nothing of Minecraft in it, so it is tested on its own.
 */
final class RankedEntries<T>
{
	static final class Entry<T>
	{
		final String id;
		final int rank;
		final T value;
		/* Whether it has thrown once: it is logged once, and used no more */
		boolean broken;

		private Entry(String id, int rank, T value)
		{
			this.id = id;
			this.rank = rank;
			this.value = value;
		}
	}

	private final List<Entry<T>> entries = new ArrayList<>();

	/** Adds {@code value} after every entry of a higher or equal rank; false, and nothing added, if the id is taken. */
	boolean add(String id, int rank, T value)
	{
		int at = this.entries.size();
		for (int i = 0; i < this.entries.size(); i++)
		{
			Entry<T> other = this.entries.get(i);
			if ( other.id.equals(id) ) return false;
			if ( other.rank < rank && at == this.entries.size() ) at = i;
		}
		this.entries.add(at, new Entry<>(id, rank, value));
		return true;
	}

	boolean isEmpty()
	{
		return this.entries.isEmpty();
	}

	/** Every entry, in order (broken ones too). */
	List<Entry<T>> all()
	{
		return this.entries;
	}

	/** The first entry, in order, that {@code test} accepts; one that throws is broken from then on. */
	@Nullable
	Entry<T> first(Predicate<? super T> test, String what)
	{
		for (Entry<T> entry : this.entries)
		{
			if ( entry.broken ) continue;
			try
			{
				if ( test.test(entry.value) ) return entry;
			} catch (RuntimeException e)
			{
				this.broke(entry, what, e);
			}
		}
		return null;
	}

	/** Logs {@code entry}'s failure once and leaves it out from then on. */
	void broke(Entry<T> entry, String what, RuntimeException e)
	{
		entry.broken = true;
		ImmersiveLibrary.LOG.error("{} {} failed; it is used no more", what, entry.id, e);
	}
}
