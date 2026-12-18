package me.whereareiam.yui.feeds.post;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import org.junit.jupiter.api.Test;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Titles each kind of event's post.
 */
class EventTitlesTest {
	private final KeyTextService texts = new KeyTextService();

	@Test
	void issuesAndPullRequests_AreTitledByWhatHappenedAndTheSubject() {
		assertEquals("feeds.posts.issue.opened #42 Add feeds", title(event(EventKind.ISSUE, EventAction.OPENED)));
		assertEquals("feeds.posts.issue.closed #42 Add feeds", title(event(EventKind.ISSUE, EventAction.CLOSED)));
		assertEquals("feeds.posts.pull-request.opened #42 Add feeds", title(event(EventKind.PULL_REQUEST, EventAction.OPENED)));
		assertEquals("feeds.posts.pull-request.closed #42 Add feeds", title(event(EventKind.PULL_REQUEST, EventAction.CLOSED)));
		assertEquals("feeds.posts.pull-request.approved #42 Add feeds", title(event(EventKind.PULL_REQUEST, EventAction.APPROVED)));
	}

	@Test
	void aMergedPullRequest_NamesItsBase_OnlyWhenItIsNotTheDefaultBranch() {
		FeedEvent.FeedEventBuilder merged = event(EventKind.PULL_REQUEST, EventAction.MERGED)
				.project(FeedProject.builder().name("whereareiam/Yui").url("https://github.com/whereareiam/Yui")
						.visibility(Visibility.PUBLIC).defaultBranch("dev").build());

		assertEquals("feeds.posts.pull-request.merged #42 Add feeds", title(merged.base("dev")));
		assertEquals("feeds.posts.pull-request.merged-into #42 Add feeds release/1.x", title(merged.base("release/1.x")));
	}

	@Test
	void aComment_IsTitledByWhatItIsOn() {
		assertEquals("feeds.posts.comment.pull-request #42 Add feeds", title(event(EventKind.COMMENT, EventAction.ON_PULL_REQUEST)));
		assertEquals("feeds.posts.comment.issue #42 Add feeds", title(event(EventKind.COMMENT, EventAction.ON_ISSUE)));
		assertEquals("feeds.posts.comment.commit abcdef1",
				title(event(EventKind.COMMENT, EventAction.ON_COMMIT).reference("abcdef1").title(null)));
	}

	@Test
	void aPush_NamesTheRepositorysOwnNameAndTheBranch_AndAForcePushWhereTheBranchPointsNow() {
		assertEquals("feeds.posts.push.pushed Yui dev 0", title(event(EventKind.PUSH, EventAction.PUSHED).branch("dev")));
		assertEquals("feeds.posts.push.forced fix/x dee4b4d",
				title(event(EventKind.PUSH, EventAction.FORCED).branch("fix/x").head("dee4b4d0123")));
	}

	@Test
	void theOtherKinds_HaveTitlesOfTheirOwn() {
		assertEquals("feeds.posts.release.published #42 Add feeds", title(event(EventKind.RELEASE, EventAction.PUBLISHED)));
		assertEquals("feeds.posts.star whereareiam/Yui", title(event(EventKind.STAR, null)));
		assertEquals("feeds.posts.fork whereareiam/Yui asuna/Yui", title(event(EventKind.FORK, null).title("asuna/Yui")));
		assertEquals("feeds.posts.watch whereareiam/Yui", title(event(EventKind.WATCH, null)));
		assertEquals("feeds.posts.workflow-failed #42 Add feeds", title(event(EventKind.WORKFLOW_FAILED, null)));
		assertEquals("feeds.posts.discussion.created #42 Add feeds", title(event(EventKind.DISCUSSION, EventAction.CREATED)));
		assertEquals("feeds.posts.entry #42 Add feeds", title(event(EventKind.ENTRY, null)));
	}

	private String title(FeedEvent.FeedEventBuilder event) {
		return texts.resolve(EventTitles.of(event.build()));
	}
}
