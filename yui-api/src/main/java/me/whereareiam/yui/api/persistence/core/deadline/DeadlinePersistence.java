package me.whereareiam.yui.api.persistence.core.deadline;

import me.whereareiam.yui.api.deadline.Deadline;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Keeps the deadlines that are set, one per key, so that they outlive a restart.
 */
public interface DeadlinePersistence {
	/**
	 * @param deadline the deadline to keep, replacing the one of its key
	 */
	void save(@NotNull Deadline deadline);

	/**
	 * @param key the deadline's key
	 */
	void remove(@NotNull String key);

	/**
	 * @return every kept deadline
	 */
	@NotNull List<Deadline> all();
}
