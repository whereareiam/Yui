package me.whereareiam.yui.feeds.digest;

import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static me.whereareiam.yui.feeds.FeedsTestbed.DEVELOPMENT;
import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static me.whereareiam.yui.feeds.FeedsTestbed.project;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Posts what a route gathered once its digest is due, and forgets it.
 */
class DigestPostingTest {
	private static final String ROUTES = """
			stars:
			  events: [star, fork]
			  channel: development
			  digest: 1d
			  as: service
			""";

	private final FeedsTestbed feeds = new FeedsTestbed(ROUTES);

	@Test
	void aDueDigest_PostsAnEmbedForEachProject_TenToAPost() {
		for (int project = 0; project < 12; project++) {
			String name = "whereareiam/P" + project;
			feeds.publish(event(EventKind.STAR, null).project(project(name, Visibility.PUBLIC)).build());
		}

		feeds.getDigestPosting().run(due());

		assertEquals(List.of(10, 2), feeds.posts(DEVELOPMENT).stream().map(post -> post.getEmbeds().size()).toList());
		assertTrue(feeds.getEntries().findAll().isEmpty());
	}

	@Test
	void aDigest_IsYuis_EvenOfARouteThatPostsAsTheService() {
		feeds.publish(event(EventKind.STAR, null).build());

		feeds.getDigestPosting().run(due());

		assertEquals(List.of("Yui"), feeds.authors(DEVELOPMENT));
	}

	@Test
	void theDigestOfARouteThatIsGone_IsDropped() {
		feeds.publish(event(EventKind.STAR, null).build());
		feeds.getRoutes().stop();

		feeds.getDigestPosting().run(due());

		assertTrue(feeds.postedNothing());
		assertTrue(feeds.getEntries().findAll().isEmpty());
	}

	private Deadline due() {
		return feeds.getDeadlines().find(Digests.key("stars")).orElseThrow();
	}
}
