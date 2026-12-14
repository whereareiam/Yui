package me.whereareiam.yui.feeds.source.rss;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.rss.model.NewsEntry;
import me.whereareiam.yui.feeds.source.rss.model.NewsFeed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Turns a new entry of a news feed into Feeds' entry, about the feed by the name {@code settings.yml} gives it, which
 * {@code feeds:project} matches. What the entry says loses its HTML. A feed anyone can fetch is public.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class RssEntries {
	/**
	 * The key {@code feeds:source} matches.
	 */
	static final String SOURCE = "rss";

	private static final Pattern TAG = Pattern.compile("<[^>]*>");
	private static final Pattern SPACE = Pattern.compile("\\s+");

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
				.sender(entry.getAuthor())
				.title(entry.getTitle())
				.url(entry.getLink())
				.summary(plain(entry.getSummary()))
				.build();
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

	private static @Nullable String plain(@Nullable String html) {
		if (html == null) return null;

		String text = TAG.matcher(html).replaceAll(" ")
				.replace("&nbsp;", " ")
				.replace("&lt;", "<")
				.replace("&gt;", ">")
				.replace("&quot;", "\"")
				.replace("&#39;", "'")
				.replace("&amp;", "&");

		return SPACE.matcher(text).replaceAll(" ").strip();
	}
}
