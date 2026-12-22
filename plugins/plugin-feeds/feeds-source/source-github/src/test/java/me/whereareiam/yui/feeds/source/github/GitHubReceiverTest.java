package me.whereareiam.yui.feeds.source.github;

import me.whereareiam.yui.api.exception.WebhookRefusedException;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.ReleaseHistory;
import me.whereareiam.yui.feeds.source.WebhookSignature;
import me.whereareiam.yui.feeds.source.github.model.GitHubSettings;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Receives a GitHub App's webhooks and hands Feeds their events.
 */
class GitHubReceiverTest {
	private static final String SECRET = "secret";
	private static final String REPOSITORY = """
			"repository": {"full_name": "whereareiam/Yui", "html_url": "https://github.com/whereareiam/Yui", "private": false,
			"default_branch": "dev"},
			"sender": {"login": "asuna", "html_url": "https://github.com/asuna", "avatar_url": "https://avatars.example/asuna"}
			""";

	private final List<FeedEvent> published = new ArrayList<>();
	private final GitHubReceiver receiver = new GitHubReceiver(settings(), new GitHubEvents(new GitHubConversations()), published::add,
			new ReleaseHistory(new ManualScheduler(Clock.systemUTC()), GitHubFeed.ID, project -> Optional.empty()));

	@Test
	void aRequestNotSignedWithTheSecret_IsRefused() {
		byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
		WebhookRequest request = new WebhookRequest(Map.of("X-GitHub-Event", List.of("star"),
				"X-Hub-Signature-256", List.of("sha256=" + WebhookSignature.sign("other", body))), body);

		WebhookRefusedException refused = assertThrows(WebhookRefusedException.class, () -> receiver.receive(request));

		assertEquals(WebhookRefusedException.Reason.UNSIGNED, refused.getReason());
		assertTrue(published.isEmpty());
	}

	@Test
	void aSignedBodyThatIsNoJson_IsMalformed() {
		WebhookRefusedException refused = assertThrows(WebhookRefusedException.class, () -> receive("star", "<html>"));

		assertEquals(WebhookRefusedException.Reason.MALFORMED, refused.getReason());
	}

	@Test
	void aWorkflowStillRunning_IsTaken_AndPostsNothing() {
		receive("workflow_run", """
				{"action": "in_progress", "workflow_run": {"name": "Checks", "html_url": "https://github.com/r/2",
				"conclusion": null, "head_branch": "dev"}, %s}
				""".formatted(REPOSITORY));

		assertTrue(published.isEmpty());
	}

	@Test
	void aPublishedRelease_IsARelease_NamedByItsTag() {
		receive("release", """
				{"action": "published", "release": {"tag_name": "v1.2.0", "name": "v1.2.0", "html_url": "https://github.com/r/1",
				"body": "Notes", "draft": false, "prerelease": true}, %s}
				""".formatted(REPOSITORY));

		FeedEvent release = only();
		assertEquals(EventKind.RELEASE, release.getKind());
		assertEquals(EventAction.PRERELEASED, release.getAction());
		assertEquals("v1.2.0", release.getReference());
		assertNull(release.getTitle());
		assertEquals("whereareiam/Yui", release.getProject().getName());
		assertEquals(Visibility.PUBLIC, release.getProject().getVisibility());
		assertEquals("asuna", release.senderName());
		assertEquals("https://github.com/asuna", Objects.requireNonNull(release.getSender()).getUrl());
		assertEquals("https://avatars.example/asuna", release.getSender().getAvatar());
		assertEquals("dev", release.getProject().getDefaultBranch());
	}

	@Test
	void aPushToABranch_ListsItsCommits() {
		receive("push", """
				{"ref": "refs/heads/dev", "compare": "https://github.com/c", "deleted": false, "commits": [
				{"id": "abcdef123", "message": "Add feeds", "url": "https://github.com/c/1",
				"author": {"name": "Asuna", "username": "asuna"}}
				], %s}
				""".formatted(REPOSITORY));

		FeedEvent push = only();
		assertEquals(EventKind.PUSH, push.getKind());
		assertEquals(EventAction.PUSHED, push.getAction());
		assertEquals("dev", push.getBranch());
		assertEquals("asuna", push.getCommits().getFirst().getAuthor());
	}

	@Test
	void aForcePush_IsForced_EvenWithoutNewCommits_AndNamesWhereTheBranchPointsNow() {
		receive("push", """
				{"ref": "refs/heads/fix/x", "compare": "https://github.com/c", "deleted": false, "forced": true,
				"after": "dee4b4d0123", "commits": [], %s}
				""".formatted(REPOSITORY));

		FeedEvent push = only();
		assertEquals(EventAction.FORCED, push.getAction());
		assertEquals("dee4b4d0123", push.getHead());
		assertEquals("fix/x", push.getBranch());
	}

	@Test
	void anOpenedIssue_CarriesItsLabels() {
		receive("issues", """
				{"action": "opened", "issue": {"number": 313, "title": "Action summary list", "html_url": "https://github.com/i/313",
				"body": "Too long", "labels": [{"name": "bug"}, {"name": "forms"}]}, %s}
				""".formatted(REPOSITORY));

		FeedEvent issue = only();
		assertEquals(EventAction.OPENED, issue.getAction());
		assertEquals(List.of("bug", "forms"), issue.getLabels());
	}

	@Test
	void aClosedPullRequestThatWasMerged_IsMerged() {
		receive("pull_request", """
				{"action": "closed", "pull_request": {"number": 42, "title": "Add feeds", "html_url": "https://github.com/p/42",
				"merged": true, "head": {"ref": "feature/feeds"}, "base": {"ref": "dev"}}, %s}
				""".formatted(REPOSITORY.replace("\"private\": false", "\"private\": true")));

		FeedEvent merged = only();
		assertEquals(EventKind.PULL_REQUEST, merged.getKind());
		assertEquals(EventAction.MERGED, merged.getAction());
		assertEquals("#42", merged.getReference());
		assertEquals("feature/feeds", merged.getBranch());
		assertEquals("dev", merged.getBase());
		assertEquals("GitHub", merged.getSource().getName());
		assertEquals(Visibility.PRIVATE, merged.getProject().getVisibility());
	}

	@Test
	void aReviewThatAsksForChanges_AsksForChanges() {
		receive("pull_request_review", """
				{"action": "submitted", "review": {"state": "changes_requested", "html_url": "https://github.com/p/42#r", "body": "Hm"},
				"pull_request": {"number": 42, "title": "Add feeds"}, %s}
				""".formatted(REPOSITORY));

		assertEquals(EventAction.CHANGES_REQUESTED, only().getAction());
	}

	@Test
	void aCommentOnAnIssueThatIsAPullRequest_IsOnAPullRequest() {
		receive("issue_comment", """
				{"action": "created", "comment": {"html_url": "https://github.com/p/42#c", "body": "Nice"},
				"issue": {"number": 42, "title": "Add feeds", "pull_request": {"url": "https://api.github.com/p/42"}}, %s}
				""".formatted(REPOSITORY));

		FeedEvent comment = only();
		assertEquals(EventKind.COMMENT, comment.getKind());
		assertEquals(EventAction.ON_PULL_REQUEST, comment.getAction());
		assertEquals("Nice", comment.getSummary());
	}

	@Test
	void aStar_AndAFailedWorkflowRun_AreTheirKinds() {
		receive("star", "{\"action\": \"created\", %s}".formatted(REPOSITORY));
		receive("workflow_run", """
				{"action": "completed", "workflow_run": {"name": "Build", "html_url": "https://github.com/w/1", "head_branch": "dev",
				"conclusion": "failure"}, %s}
				""".formatted(REPOSITORY));

		assertEquals(List.of(EventKind.STAR, EventKind.WORKFLOW_FAILED), published.stream().map(FeedEvent::getKind).toList());
		assertEquals("https://github.com/whereareiam/Yui", published.get(0).getUrl());
		assertEquals("Build", published.get(1).getDetails().get("workflow_run.name"));
		assertEquals("asuna", published.get(0).getDetails().get("sender.login"));
		assertEquals("dev", published.get(1).getBranch());
	}

	@Test
	void whatFeedsDoesNotPost_IsAcceptedAndDropped() {
		receive("watch", "{\"action\": \"started\", %s}".formatted(REPOSITORY));
		receive("star", "{\"action\": \"deleted\", %s}".formatted(REPOSITORY));
		receive("workflow_run", "{\"action\": \"completed\", \"workflow_run\": {\"conclusion\": \"success\"}, %s}".formatted(REPOSITORY));
		receive("ping", "{\"zen\": \"Keep it logically awesome.\"}");

		assertTrue(published.isEmpty());
	}

	private void receive(String event, String json) {
		byte[] body = json.getBytes(StandardCharsets.UTF_8);
		receiver.receive(new WebhookRequest(Map.of("X-GitHub-Event", List.of(event),
				"X-Hub-Signature-256", List.of("sha256=" + WebhookSignature.sign(SECRET, body))), body));
	}

	private FeedEvent only() {
		assertEquals(1, published.size());
		return published.getFirst();
	}

	@SuppressWarnings("unchecked")
	private static ObjectProvider<GitHubSettings> settings() {
		ObjectProvider<GitHubSettings> settings = mock(ObjectProvider.class);
		when(settings.getObject()).thenReturn(new GitHubSettings(SECRET));

		return settings;
	}

	@Test
	void aRepositorysWebsite_IsItsHomepage_AndAnEmptyOneIsNone() {
		receive("star", """
				{"action": "created", %s}
				""".formatted(REPOSITORY.replace("\"private\": false", "\"private\": false, \"homepage\": \"https://yui.example\"")));
		receive("star", """
				{"action": "created", %s}
				""".formatted(REPOSITORY.replace("\"private\": false", "\"private\": false, \"homepage\": \"\"")));

		assertEquals("https://yui.example", published.get(0).getProject().getHomepage());
		assertNull(published.get(1).getProject().getHomepage());
	}
}
