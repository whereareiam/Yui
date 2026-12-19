package me.whereareiam.yui.feeds.source.rss;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.model.FeedSender;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.rss.model.NewsEntry;
import me.whereareiam.yui.feeds.source.rss.model.NewsFeed;
import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Turns a new entry of a news feed into Feeds' entry, about the feed by the name {@code settings.yml} gives it, which
 * {@code feeds:project} matches; what the entry says keeps its HTML, which the post makes plain. A feed anyone can
 * fetch is public.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class RssEntries {
	/**
	 * The key {@code feeds:source} matches.
	 */
	static final String SOURCE = "rss";

	/**
	 * @param name  the feed's name in {@code settings.yml}
	 * @param uri   where it is fetched
	 * @param feed  the feed
	 * @param entry its new entry
	 * @return the event
	 */
	static @NotNull FeedEvent of(@NotNull String name, @NotNull URI uri, @NotNull NewsFeed feed, @NotNull NewsEntry entry) {
		FeedProject project = FeedProject.builder()
				.name(name)
				.url(Objects.requireNonNullElse(feed.getLink(), uri.toString()))
				.visibility(Visibility.PUBLIC)
				.build();

		return FeedEvent.builder()
				.source(FeedSource.builder().key(SOURCE).name(name).build())
				.kind(EventKind.ENTRY)
				.project(project)
				.sender(entry.getAuthor() == null ? null : FeedSender.builder().name(entry.getAuthor()).build())
				.title(entry.getTitle())
				.url(entry.getLink())
				.summary(entry.getSummary())
				.details(details(feed, entry))
				.build();
	}

	// What the feed tells of itself and of the entry beyond what the event holds.
	private static Map<String, String> details(NewsFeed feed, NewsEntry entry) {
		Map<String, String> details = new LinkedHashMap<>();
		details.put("entry.id", entry.getId());
		if (feed.getTitle() != null) details.put("feed.title", feed.getTitle());
		if (feed.getLink() != null) details.put("feed.link", feed.getLink());

		return details;
	}

	/**
	 * @param entry an entry
	 * @return the SHA-256 of its id, in hexadecimal, as the table keeps it
	 */
	static @NotNull String key(@NotNull NewsEntry entry) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(entry.getId().getBytes(StandardCharsets.UTF_8));

			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("Every Java runtime has SHA-256", impossible);
		}
	}
}
