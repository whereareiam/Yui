package me.whereareiam.yui.feeds.source.rss.model;

import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One entry of a news feed: its id ({@code guid} or {@code id}, else its link or title), headline, link, what it says
 * and who wrote it.
 */
@Getter
@Builder
public final class NewsEntry {
	private final @NotNull String id;
	private final @Nullable String title;
	private final @Nullable String link;
	private final @Nullable String summary;
	private final @Nullable String author;
}
