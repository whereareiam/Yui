package me.whereareiam.yui.feeds.source.rss;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.feeds.api.FeedPublisher;
import me.whereareiam.yui.feeds.source.FeedFetcher;
import me.whereareiam.yui.feeds.source.NewItems;
import me.whereareiam.yui.feeds.source.rss.entity.SeenEntryEntity;
import me.whereareiam.yui.feeds.source.rss.model.NewsFeed;
import me.whereareiam.yui.feeds.source.rss.model.RssSettings;
import me.whereareiam.yui.feeds.source.rss.repository.SeenEntryRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * Looks at the feeds of {@code settings.yml} every {@code every}, from half a minute after the plugin starts, and hands
 * Feeds each entry it has not seen, oldest first. The first look at a feed only learns its entries. A feed that cannot
 * be fetched or read is logged and looked at again next time.
 */
@Slf4j
@Component
public class RssPoller implements Reloadable {
	private static final Duration FIRST = Duration.ofSeconds(30);

	private final AtomicReference<ScheduledJob> job = new AtomicReference<>();

	private final @NotNull ObjectProvider<RssSettings> settings;
	private final @NotNull Scheduler scheduler;
	private final @NotNull FeedFetcher fetcher;
	private final @NotNull SeenEntryRepository seen;
	private final @NotNull FeedPublisher feeds;

	public RssPoller(
			@NotNull ObjectProvider<RssSettings> settings,
			@NotNull Scheduler scheduler,
			@NotNull SeenEntryRepository seen,
			@NotNull FeedPublisher feeds
	) {
		this.settings = settings;
		this.scheduler = scheduler;
		this.fetcher = new FeedFetcher(scheduler, RssFeed.ID);
		this.seen = seen;
		this.feeds = feeds;
	}

	/**
	 * Starts looking.
	 */
	public void start() {
		schedule();
	}

	@Override
	public void reload() {
		if (job.get() != null) schedule();
	}

	/**
	 * Looks at every feed once.
	 */
	void poll() {
		for (Map.Entry<ConfigId, URI> feed : settings.getObject().getFeeds().entrySet()) {
			try {
				poll(feed.getKey().toString(), feed.getValue());
			} catch (IOException failure) {
				log.warn("[Feeds] The feed {} could not be looked at: {}", feed.getKey(), failure.getMessage());
			}
		}
	}

	/**
	 * Looks at one feed in a document fetched for it.
	 *
	 * @param name     the feed's name
	 * @param uri      where it is fetched
	 * @param document what was fetched
	 * @throws IOException when it is no feed
	 */
	void look(@NotNull String name, @NotNull URI uri, byte @NotNull [] document) throws IOException {
		NewsFeed feed = NewsFeedReader.read(document);
		Set<String> known = seen.findByFeed(name).stream().map(SeenEntryEntity::getEntry).collect(Collectors.toSet());

		NewItems.of(feed.getEntries(), RssEntries::key, known).reversed()
				.forEach(entry -> feeds.publish(RssEntries.of(name, uri, feed, entry)));
		feed.getEntries().stream()
				.map(RssEntries::key)
				.distinct()
				.filter(key -> !known.contains(key))
				.forEach(key -> seen.save(new SeenEntryEntity(name, key)));
	}

	private void poll(String name, URI uri) throws IOException {
		look(name, uri, fetcher.fetch(uri));
	}

	private void schedule() {
		Duration every = Duration.ofSeconds(settings.getObject().getEvery().getSeconds());
		ScheduledJob previous = job.getAndSet(scheduler.every("look at the news feeds", FIRST, every, this::poll));
		if (previous != null) previous.cancel();
	}
}
