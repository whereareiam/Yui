package me.whereareiam.yui.feeds.source.rss.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * An element of RSS or Atom that Feeds reads, by its name without namespace: RSS's {@code item}, {@code guid},
 * {@code description}, {@code creator} of Dublin Core and {@code encoded} of its content module, Atom's {@code entry},
 * {@code id}, {@code summary}, {@code content} and an {@code author}'s {@code name}.
 */
@Getter
@RequiredArgsConstructor
public enum FeedElement {
	ITEM("item"),
	ENTRY("entry"),
	TITLE("title"),
	LINK("link"),
	GUID("guid"),
	ID("id"),
	DESCRIPTION("description"),
	SUMMARY("summary"),
	ENCODED("encoded"),
	CONTENT("content"),
	AUTHOR("author"),
	CREATOR("creator"),
	NAME("name"),
	/**
	 * Any other, which Feeds skips.
	 */
	OTHER("");

	/**
	 * How a feed names it.
	 */
	private final @NotNull String key;

	/**
	 * @param key the element's name without namespace
	 * @return the one it names, {@link #OTHER} for any other
	 */
	public static @NotNull FeedElement of(@Nullable String key) {
		return Arrays.stream(values())
				.filter(value -> value != OTHER && value.key.equalsIgnoreCase(key))
				.findFirst()
				.orElse(OTHER);
	}
}
