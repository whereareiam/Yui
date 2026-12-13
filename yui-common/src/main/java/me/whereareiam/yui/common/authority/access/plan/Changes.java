package me.whereareiam.yui.common.authority.access.plan;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;

/**
 * The overwrites one check writes and takes, of members or of roles, by their ids.
 */
@Value
public class Changes {
	/**
	 * The overwrites to write.
	 */
	@NotNull Map<Long, Overwrite> writes;

	/**
	 * The ids whose overwrite to take.
	 */
	@NotNull Set<Long> takes;

	/**
	 * @return whether nothing is written or taken
	 */
	public boolean isEmpty() {
		return writes.isEmpty() && takes.isEmpty();
	}

	/**
	 * @param present the ids that have an overwrite on the channel now
	 * @return how many overwrites the channel has more after the changes, fewer when negative
	 */
	int growth(@NotNull Set<Long> present) {
		long added = writes.keySet().stream().filter(id -> !present.contains(id)).count();
		long taken = takes.stream().filter(present::contains).count();

		return Math.toIntExact(added - taken);
	}
}
