package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static me.whereareiam.yui.feeds.FeedsTestbed.DEVELOPMENT;
import static me.whereareiam.yui.feeds.FeedsTestbed.NEWS;
import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Posts as Yui, or as the service an event comes from when the route says so.
 */
class FeedPostsTest {
	private static final String ROUTES = """
			development:
			  events: [push]
			  channel: development
			  as: service
			news:
			  events: [push]
			  channel: news
			""";

	private final FeedsTestbed feeds = new FeedsTestbed(ROUTES);

	@Test
	void aRouteThatPostsAsTheService_PostsUnderItsName_AndAnotherAsYui() {
		feeds.publish(event(EventKind.PUSH, EventAction.PUSHED).branch("dev").build());
		feeds.publish(event(EventKind.PULL_REQUEST, EventAction.OPENED).build());

		assertEquals(List.of("GitHub"), feeds.authors(DEVELOPMENT));
		assertEquals(List.of("Yui"), feeds.authors(NEWS));
	}
}
