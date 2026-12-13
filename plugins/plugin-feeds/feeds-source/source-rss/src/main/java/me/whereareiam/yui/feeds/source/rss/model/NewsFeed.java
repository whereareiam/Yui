package me.whereareiam.yui.feeds.source.rss.model;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A news feed as Feeds read it, RSS or Atom alike: its title, where it is, and its entries in the
 * feed's order.
 */
@Getter
public final class NewsFeed {
	private final @Nullable String title;
	private final @Nullable String link;
	private final @NotNull List<NewsEntry> entries;

	/**
	 * @param title the feed's title
	 * @param link where the feed is
	 * @param entries its entries in the feed's order
	 */
	public NewsFeed(@Nullable String title, @Nullable String link, @NotNull List<NewsEntry> entries) {
		this.title = title;
		this.link = link;
		this.entries = List.copyOf(entries);
	}
}
