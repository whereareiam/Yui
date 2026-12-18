package me.whereareiam.yui.feeds.source;

import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.model.ListedRelease;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Finds the release before one in a repository's list, newest first.
 */
class ReleaseHistoryTest {
	private static final List<ListedRelease> RELEASES = List.of(
			listed("3.1.0-beta.2", false, true),
			listed("3.1.0-beta.1", false, true),
			listed("3.0.2", true, false),
			listed("3.0.1", false, false),
			listed("3.0.0", false, false));

	@Test
	void aRelease_FollowsTheLastReleaseBeforeIt_LeavingOutDraftsAndPreReleases() {
		assertEquals(Optional.of("3.0.1"), ReleaseHistory.previous(RELEASES, "3.1.0-beta.1", false));
		assertEquals(Optional.of("3.0.0"), ReleaseHistory.previous(RELEASES, "3.0.1", false));
	}

	@Test
	void aPreRelease_FollowsTheLastOneBeforeIt_OfEitherKind() {
		assertEquals(Optional.of("3.1.0-beta.1"), ReleaseHistory.previous(RELEASES, "3.1.0-beta.2", true));
	}

	@Test
	void theFirstRelease_AndOneTheListDoesNotHold_FollowNone() {
		assertEquals(Optional.empty(), ReleaseHistory.previous(RELEASES, "3.0.0", false));
		assertEquals(Optional.empty(), ReleaseHistory.previous(RELEASES, "9.9.9", false));
	}

	@Test
	void theListAsTheServiceSendsIt_IsRead() {
		byte[] body = """
				[{"tag_name": "3.0.1", "draft": false, "prerelease": false, "name": "3.0.1"}]
				""".getBytes(StandardCharsets.UTF_8);

		ListedRelease release = FeedJson.read(body, ListedRelease[].class).orElseThrow()[0];
		assertEquals("3.0.1", release.getTagName());
		assertFalse(release.isPrerelease());
	}

	@Test
	void anEventThatIsNoReleaseOfAPublicProject_IsHandedOnAtOnce_AsItIs() {
		List<FeedEvent> published = new ArrayList<>();
		ReleaseHistory history = new ReleaseHistory(new ManualScheduler(Clock.systemUTC()), "feeds-test",
				project -> Optional.of(URI.create("https://example.invalid/releases")));
		FeedEvent push = event(EventKind.PUSH, EventAction.PUSHED, Visibility.PUBLIC);
		FeedEvent hidden = event(EventKind.RELEASE, EventAction.PUBLISHED, Visibility.PRIVATE);

		history.publish(push, published::add);
		history.publish(hidden, published::add);

		assertEquals(2, published.size());
		assertSame(push, published.get(0));
		assertSame(hidden, published.get(1));
	}

	private static FeedEvent event(EventKind kind, EventAction action, Visibility visibility) {
		return FeedEvent.builder()
				.source(FeedSource.builder().key("github").name("GitHub").build())
				.kind(kind)
				.action(action)
				.project(FeedProject.builder().name("whereareiam/Identica").url("https://github.com/whereareiam/Identica")
						.visibility(visibility).build())
				.reference("3.0.1")
				.build();
	}

	private static ListedRelease listed(String tag, boolean draft, boolean prerelease) {
		return ListedRelease.builder().tagName(tag).draft(draft).prerelease(prerelease).build();
	}
}
