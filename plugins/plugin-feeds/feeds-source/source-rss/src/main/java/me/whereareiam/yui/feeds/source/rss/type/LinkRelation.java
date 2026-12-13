package me.whereareiam.yui.feeds.source.rss.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * What an Atom {@code link} is to its entry, by its {@code rel}. Feeds takes the {@link #ALTERNATE} one, the entry's
 * own page, which a link without {@code rel} is too.
 */
@Getter
@RequiredArgsConstructor
public enum LinkRelation {
	ALTERNATE("alternate"),
	/**
	 * Any other, such as {@code self} or {@code enclosure}.
	 */
	OTHER("");

	/**
	 * How a feed names it.
	 */
	private final @NotNull String key;

	/**
	 * @param rel the link's {@code rel}, or null when it has none
	 * @return the one it names, {@link #ALTERNATE} without one, {@link #OTHER} for any other
	 */
	public static @NotNull LinkRelation of(@Nullable String rel) {
		if (rel == null) return ALTERNATE;

		return Arrays.stream(values()).filter(value -> value != OTHER && value.key.equalsIgnoreCase(rel)).findFirst().orElse(OTHER);
	}
}
