package me.whereareiam.yui.feeds.source;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * What a polling source fetched that it has not seen before. The first look at a project or feed only learns what is
 * there, so that adding one does not post its whole history.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NewItems {
	/**
	 * @param fetched what was fetched
	 * @param id      gives an item's id
	 * @param seen    the ids of the items seen before; none for the first look
	 * @return the items not seen before, in the order fetched; none at the first look
	 */
	public static <T> @NotNull List<T> of(@NotNull List<T> fetched, @NotNull Function<T, String> id, @NotNull Set<String> seen) {
		if (seen.isEmpty()) return List.of();

		return fetched.stream().filter(item -> !seen.contains(id.apply(item))).toList();
	}
}
