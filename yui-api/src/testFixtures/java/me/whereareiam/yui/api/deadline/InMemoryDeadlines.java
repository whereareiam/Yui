package me.whereareiam.yui.api.deadline;

import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * {@link Deadlines} for the tests of Yui and its plugins: keeps the deadlines that are set, by key, and never runs
 * them; a test reads them and runs their action itself.
 */
public final class InMemoryDeadlines implements Deadlines {
	private final Map<String, Deadline> set = new LinkedHashMap<>();

	@Override
	public void set(@NotNull Deadline deadline) {
		set.put(deadline.getKey(), deadline);
	}

	@Override
	public boolean touch(@NotNull String key, @NotNull Instant dueAt) {
		Deadline current = set.get(key);
		if (current == null) return false;

		set.put(key, current.withDueAt(dueAt));

		return true;
	}

	@Override
	public boolean cancel(@NotNull String key) {
		return set.remove(key) != null;
	}

	@Override
	public @NotNull Optional<Deadline> find(@NotNull String key) {
		return Optional.ofNullable(set.get(key));
	}

	/**
	 * @return every deadline that is set, in the order they were first set
	 */
	public @NotNull List<Deadline> all() {
		return List.copyOf(set.values());
	}
}
