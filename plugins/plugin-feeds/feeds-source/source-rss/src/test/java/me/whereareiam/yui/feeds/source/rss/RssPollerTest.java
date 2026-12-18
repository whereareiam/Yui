package me.whereareiam.yui.feeds.source.rss;

import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.source.rss.entity.SeenEntryEntity;
import me.whereareiam.yui.feeds.source.rss.repository.SeenEntryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Hands Feeds the entries of a news feed it has not seen, as plain text.
 */
class RssPollerTest {
	private static final URI FEED = URI.create("https://yui.example.org/rss.xml");

	private final List<FeedEvent> published = new ArrayList<>();
	@SuppressWarnings("unchecked")
	private final RssPoller poller = new RssPoller(mock(ObjectProvider.class), new ManualScheduler(Clock.systemUTC()), new Seen(),
			published::add);

	@Test
	void theFirstLook_PostsNothing_AndALaterOne_TheNewEntriesOldestFirst() throws IOException {
		poller.look("news", FEED, feed("1"));
		assertTrue(published.isEmpty());

		poller.look("news", FEED, feed("3", "2", "1"));
		poller.look("news", FEED, feed("3", "2", "1"));

		assertEquals(List.of("Post 2", "Post 3"), published.stream().map(FeedEvent::getTitle).toList());
		FeedEvent entry = published.getFirst();
		assertEquals(EventKind.ENTRY, entry.getKind());
		assertEquals("news", entry.getProject().getName());
		assertEquals("https://yui.example.org", entry.getProject().getUrl());
		assertEquals("<p>Hello &amp; welcome</p>", entry.getSummary());
	}

	private static byte[] feed(String... posts) {
		String items = Stream.of(posts).map(post -> """
				<item><title>Post %s</title><guid>%s</guid><description>&lt;p&gt;Hello &amp;amp; welcome&lt;/p&gt;</description></item>
				""".formatted(post, post)).collect(Collectors.joining());

		return "<rss><channel><title>News</title><link>https://yui.example.org</link>%s</channel></rss>".formatted(items)
				.getBytes(StandardCharsets.UTF_8);
	}

	/**
	 * The entries seen, in memory.
	 */
	private static final class Seen extends InMemoryRepository<SeenEntryEntity, String> implements SeenEntryRepository {
		private Seen() {
			super(SeenEntryEntity::getId);
		}

		@Override
		public List<SeenEntryEntity> findByFeed(String feed) {
			return findAll(seen -> feed.equals(seen.getFeed()));
		}
	}
}
