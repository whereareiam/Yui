package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.feeds.FeedsTestbed;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.message.GeneratedActivityMessages;
import me.whereareiam.yui.feeds.message.GeneratedPostMessages;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Checks the two sets of message keys independently of the mapping used to select them.
 */
class EventTitlesTest {
	private static final FeedSource PROJECT = FeedSource.builder().key("forgejo").name("Forgejo").build();

	private final EventView view = new EventView(new KeyTextService(), FeedsTestbed.embeds());

	@ParameterizedTest
	@CsvSource({
			"RELEASE, PUBLISHED, release.published, released",
			"RELEASE, PRERELEASED, release.prereleased, prereleased",
			"PUSH, , push, push",
			"PULL_REQUEST, OPENED, pull-request.opened, opened-pr",
			"PULL_REQUEST, CLOSED, pull-request.closed, closed-pr",
			"PULL_REQUEST, REOPENED, pull-request.reopened, reopened-pr",
			"PULL_REQUEST, MERGED, pull-request.merged, merged-pr",
			"PULL_REQUEST, APPROVED, pull-request.approved, approved-pr",
			"PULL_REQUEST, CHANGES_REQUESTED, pull-request.changes-requested, changes-requested",
			"PULL_REQUEST, REVIEWED, pull-request.reviewed, reviewed-pr",
			"ISSUE, OPENED, issue.opened, opened-issue",
			"ISSUE, CLOSED, issue.closed, closed-issue",
			"ISSUE, REOPENED, issue.reopened, reopened-issue",
			"COMMENT, ON_ISSUE, comment, comment",
			"COMMENT, ON_PULL_REQUEST, comment, comment",
			"COMMENT, ON_COMMIT, comment, comment",
			"COMMENT, ON_DISCUSSION, comment, comment",
			"DISCUSSION, CREATED, discussion.created, started-discussion",
			"DISCUSSION, ANSWERED, discussion.answered, answered-discussion",
			"STAR, , star, star",
			"FORK, , fork, fork",
			"WATCH, , watch, watch",
			"WORKFLOW_FAILED, , workflow-failed, failed",
			"ENTRY, , entry, entry"
	})
	void eachPresentation_UsesTheExpectedMessage(EventKind kind, @Nullable EventAction action, String project, String activity) {
		FeedEvent source = event(kind, action).build();
		EventTitles.Title title = EventTitles.of(source);

		assertEquals("feeds.posts." + project, title.project(new GeneratedPostMessages(), source).getKey());
		assertEquals("feeds.activity." + activity, title.activity(new GeneratedActivityMessages(), source).getKey());
	}

	@Test
	void theTitleIndex_CoversExactlyTheEventsAcceptedByFeeds() {
		for (EventKind kind : EventKind.values()) {
			check(kind, null, kind.getActions().isEmpty());
			for (EventAction action : EventAction.values()) check(kind, action, kind.getActions().contains(action));
		}
	}

	private void check(EventKind kind, @Nullable EventAction action, boolean supported) {
		FeedEvent source = event(kind, action).build();
		if (!supported) {
			assertThrows(IllegalArgumentException.class, () -> EventTitles.of(source), () -> kind + " " + action);
			return;
		}

		view.render(source);
		view.render(source.toBuilder().source(PROJECT).build());
	}
}
