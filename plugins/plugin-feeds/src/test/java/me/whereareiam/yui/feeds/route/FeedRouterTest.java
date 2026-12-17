package me.whereareiam.yui.feeds.route;

import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static me.whereareiam.yui.feeds.FeedsTestbed.ANNOUNCEMENTS;
import static me.whereareiam.yui.feeds.FeedsTestbed.DEVELOPMENT;
import static me.whereareiam.yui.feeds.FeedsTestbed.NEWS;
import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static me.whereareiam.yui.feeds.FeedsTestbed.project;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Routes an event to the channels of the routes that take it, the first route of each channel alone.
 */
class FeedRouterTest {
	private static final String ROUTES = """
			releases:
			  when:
			    - feeds:visibility: public
			  events: [release]
			  channel: announcements
			merged:
			  events: [pull_request.merged]
			  channel: announcements
			development:
			  events: [release, pull_request, push]
			  channel: development
			stars:
			  events: [star, fork]
			  channel: development
			  digest: 1d
			""";
	private static final String RELEASED = "[whereareiam/Yui] feeds.activity.released #42 Add feeds";
	private static final String OPENED = "[whereareiam/Yui] feeds.activity.opened-pr #42";
	private static final String MERGED = "[whereareiam/Yui] feeds.activity.merged-pr #42";

	private final FeedsTestbed feeds = new FeedsTestbed(ROUTES);

	@Test
	void anEvent_IsPostedOnceInEachChannelWhoseRouteTakesIt() {
		feeds.publish(event(EventKind.RELEASE, EventAction.PUBLISHED).build());

		assertEquals(List.of(RELEASED), feeds.titles(ANNOUNCEMENTS));
		assertEquals(List.of(RELEASED), feeds.titles(DEVELOPMENT));
	}

	@Test
	void aRoute_TakesNoEventItsConditionsRefuse() {
		feeds.publish(event(EventKind.RELEASE, EventAction.PUBLISHED).project(project("whereareiam/Secret", Visibility.PRIVATE)).build());

		assertEquals(List.of(), feeds.titles(ANNOUNCEMENTS));
		assertEquals(List.of("[whereareiam/Secret] feeds.activity.released #42 Add feeds"), feeds.titles(DEVELOPMENT));
	}

	@Test
	void aRoute_TakesOnlyTheActionItNames() {
		feeds.publish(event(EventKind.PULL_REQUEST, EventAction.OPENED).build());
		feeds.publish(event(EventKind.PULL_REQUEST, EventAction.MERGED).build());

		assertEquals(List.of(MERGED), feeds.titles(ANNOUNCEMENTS));
		assertEquals(List.of(OPENED, MERGED), feeds.titles(DEVELOPMENT));
	}

	@Test
	void anIgnoredSender_IsPostedNowhere() {
		feeds.publish(event(EventKind.PULL_REQUEST, EventAction.OPENED).sender("Dependabot[bot]").build());

		assertTrue(feeds.postedNothing());
		assertTrue(feeds.getScheduler().waiting().isEmpty());
	}

	@Test
	void anEvent_WithAnActionItsKindDoesNotHave_IsRefused() {
		FeedEvent wrong = event(EventKind.STAR, EventAction.MERGED).build();

		assertThrows(IllegalArgumentException.class, () -> feeds.getRouter().publish(wrong));
	}

	@Test
	void aDigestedKind_IsGatheredUntilTheDigestIsDue() {
		feeds.publish(event(EventKind.STAR, null).sender("asuna").build());
		feeds.publish(event(EventKind.STAR, null).sender("kirito").build());

		assertTrue(feeds.postedNothing());
		assertEquals(2, feeds.getEntries().findByRouteOrderByReceivedAtAsc("stars").size());

		List<Deadline> due = feeds.getDeadlines().all();
		assertEquals(1, due.size());
		assertEquals(Instant.parse("2026-12-14T10:00:00Z"), due.getFirst().getDueAt());
	}

	@Test
	void theConditionsOfSourceProjectAndSender_HoldForTheEventsTheyName() {
		FeedsTestbed named = new FeedsTestbed("""
				ours:
				  when:
				    - feeds:source: [github, forgejo]
				    - feeds:project: ["whereareiam/*"]
				    - feeds:sender: [asuna]
				  events: [issue]
				  channel: news
				""");

		named.publish(event(EventKind.ISSUE, EventAction.OPENED).build());
		named.publish(event(EventKind.ISSUE, EventAction.OPENED).project(project("someone/else", Visibility.PUBLIC)).build());
		named.publish(event(EventKind.ISSUE, EventAction.OPENED).source(FeedSource.builder().key("rss").name("News").build()).build());
		named.publish(event(EventKind.ISSUE, EventAction.OPENED).sender("kirito").build());

		assertEquals(List.of("[whereareiam/Yui] feeds.activity.opened-issue #42"), named.titles(NEWS));
	}

	@Test
	void aSharedGitHubRoute_PostsOnlyPublicProjectsOfListedOwners() {
		FeedsTestbed shared = new FeedsTestbed("""
				development:
				  when:
				    - feeds:source: [github]
				    - feeds:visibility: public
				    - feeds:project: ["whereareiam/*", "purpurcof/*"]
				  events: [push, pull_request, issue, comment, workflow_failed]
				  channel: development
				  as: service
				""");

		FeedEvent issue = event(EventKind.ISSUE, EventAction.CLOSED).build();
		shared.publish(issue);
		shared.publish(issue.toBuilder().project(project("purpurcof/Identica", Visibility.PUBLIC)).build());
		shared.publish(issue.toBuilder().project(project("purpurcof/Secret", Visibility.PRIVATE)).build());
		shared.publish(issue.toBuilder().project(project("purpurcof-other/Identica", Visibility.PUBLIC)).build());
		shared.publish(issue.toBuilder().source(FeedSource.builder().key("forgejo").name("Forgejo").build()).build());

		assertEquals(List.of("[whereareiam/Yui] feeds.activity.closed-issue #42",
				"[purpurcof/Identica] feeds.activity.closed-issue #42"), shared.titles(DEVELOPMENT));
		assertEquals(List.of("GitHub", "GitHub"), shared.authors(DEVELOPMENT));
	}

	@Test
	void anAnnouncementRoute_PostsTheReleaseAsAMessage_ThatPingsItsRoleAlone() {
		FeedsTestbed announcing = new FeedsTestbed("""
				identica:
				  events: [release]
				  channel: announcements
				  look: announcement
				  mention: identica
				""");

		announcing.publish(event(EventKind.RELEASE, EventAction.PUBLISHED).summary("# Update 1.0\n\nFirst. @everyone").build());

		MessageCreateData post = announcing.posts(ANNOUNCEMENTS).getFirst();
		assertEquals("# Update 1.0\n\nFirst. @everyone\n\n<@&40>", post.getContent());
		assertEquals(Set.of("40"), post.getMentionedRoles());
		assertTrue(post.getAllowedMentions().isEmpty());
	}

	@Test
	void anEmbedRoute_WithAMention_PingsItsRoleOverTheEmbed() {
		FeedsTestbed mentioning = new FeedsTestbed("""
				releases:
				  events: [release]
				  channel: announcements
				  mention: identica
				""");

		mentioning.publish(event(EventKind.RELEASE, EventAction.PUBLISHED).build());

		MessageCreateData post = mentioning.posts(ANNOUNCEMENTS).getFirst();
		assertEquals("<@&40>", post.getContent());
		assertEquals(List.of(RELEASED), mentioning.titles(ANNOUNCEMENTS));
	}

	@Test
	void anAnnouncementOfOtherEventsThanReleases_StopsTheStart_NamingItsRoute() {
		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> new FeedsTestbed("""
				identica:
				  events: [release, push]
				  channel: announcements
				  look: announcement
				"""));

		assertTrue(refused.getMessage().startsWith("routes/main at identica has the look announcement"));
	}
}
