package me.whereareiam.yui.feeds.source.forgejo;

import me.whereareiam.yui.api.exception.WebhookRefusedException;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.ReleaseHistory;
import me.whereareiam.yui.feeds.source.WebhookSignature;
import me.whereareiam.yui.feeds.source.forgejo.model.ForgejoSettings;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Receives Forgejo's webhooks and hands Feeds their events.
 */
class ForgejoReceiverTest {
	private static final String SECRET = "secret";
	private static final String REPOSITORY = """
			"repository": {"full_name": "arcadeya/yui-deploy", "html_url": "https://git.example.org/arcadeya/yui-deploy",
			"private": false, "internal": true, "default_branch": "main"},
			"sender": {"login": "asuna", "html_url": "https://git.example.org/asuna", "avatar_url": "https://git.example.org/avatars/1"}
			""";

	private final List<FeedEvent> published = new ArrayList<>();
	private final ForgejoReceiver receiver = new ForgejoReceiver(settings(), new ForgejoEvents(new ForgejoConversations()), published::add,
			new ReleaseHistory(new ManualScheduler(Clock.systemUTC()), ForgejoFeed.ID, project -> Optional.empty()));

	@Test
	void aRequestNotSignedWithTheSecret_IsRefused() {
		byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
		WebhookRequest request = new WebhookRequest(Map.of("X-Forgejo-Event", List.of("push")), body);

		WebhookRefusedException refused = assertThrows(WebhookRefusedException.class, () -> receiver.receive(request));

		assertEquals(WebhookRefusedException.Reason.UNSIGNED, refused.getReason());
	}

	@Test
	void aPush_ListsItsCommits_OfAnInternalRepositoryThatIsPrivate() {
		receive("push", """
				{"ref": "refs/heads/main", "compare_url": "https://git.example.org/c", "commits": [
				{"id": "abcdef123", "message": "Deploy", "url": "https://git.example.org/c/1", "author": {"name": "Asuna", "username": ""}}
				], %s}
				""".formatted(REPOSITORY));

		FeedEvent push = only();
		assertEquals(EventKind.PUSH, push.getKind());
		assertEquals(EventAction.PUSHED, push.getAction());
		assertEquals("main", push.getBranch());
		assertEquals("https://git.example.org/c", push.getUrl());
		assertEquals("main", push.getProject().getDefaultBranch());
		assertEquals("https://git.example.org/avatars/1", Objects.requireNonNull(push.getSender()).getAvatar());
		assertEquals("Asuna", push.getCommits().getFirst().getAuthor());
		assertEquals(Visibility.PRIVATE, push.getProject().getVisibility());
	}

	@Test
	void aFork_IsOfTheRepositoryThatWasForked() {
		receive("fork", """
				{"forkee": {"full_name": "arcadeya/yui", "html_url": "https://git.example.org/arcadeya/yui"},
				"repository": {"full_name": "asuna/yui", "html_url": "https://git.example.org/asuna/yui"}, "sender": {"login": "asuna"}}
				""");

		FeedEvent fork = only();
		assertEquals("arcadeya/yui", fork.getProject().getName());
		assertEquals("asuna/yui", fork.getTitle());
	}

	@Test
	void aClosedPullRequestThatWasMerged_IsMerged_FromItsBranchIntoItsBase_WithItsLabels() {
		receive("pull_request", """
				{"action": "closed", "pull_request": {"number": 7, "title": "Add feeds", "merged": true,
				"head": {"ref": "feature/feeds"}, "base": {"ref": "main"}, "labels": [{"name": "feature"}]}, %s}
				""".formatted(REPOSITORY));

		FeedEvent merged = published.getFirst();
		assertEquals(EventAction.MERGED, merged.getAction());
		assertEquals("feature/feeds", merged.getBranch());
		assertEquals("main", merged.getBase());
		assertEquals("forgejo", merged.getSource().getKey());
		assertEquals(List.of("feature"), merged.getLabels());
	}

	@Test
	void anApprovedPullRequest_AndACommentOnOne_AreTheirActions() {
		receive("pull_request_approved", """
				{"action": "reviewed", "pull_request": {"number": 7, "title": "Add feeds"}, "review": {"content": "LGTM"}, %s}
				""".formatted(REPOSITORY));
		receive("issue_comment", """
				{"action": "created", "is_pull": true, "issue": {"number": 7, "title": "Add feeds"},
				"comment": {"html_url": "https://git.example.org/p/7#c", "body": "Thanks"}, %s}
				""".formatted(REPOSITORY));

		assertEquals(List.of(EventAction.APPROVED, EventAction.ON_PULL_REQUEST), published.stream().map(FeedEvent::getAction).toList());
		assertEquals("LGTM", published.getFirst().getSummary());
	}

	@Test
	void aFailedRun_IsAFailedWorkflow_LinkingTheRun() {
		receive("action_run_failure", """
				{"action": "failure", "run": {"title": "Build", "index_in_repo": 12, "prettyref": "main",
				"repository": {"full_name": "arcadeya/yui", "html_url": "https://git.example.org/arcadeya/yui"},
				"trigger_user": {"login": "asuna"}}}
				""");

		FeedEvent failed = only();
		assertEquals(EventKind.WORKFLOW_FAILED, failed.getKind());
		assertEquals("https://git.example.org/arcadeya/yui/actions/runs/12", failed.getUrl());
		assertEquals("main", failed.getBranch());
		assertEquals("asuna", failed.senderName());
	}

	@Test
	void whatFeedsDoesNotPost_IsAcceptedAndDropped() {
		receive("create", "{%s}".formatted(REPOSITORY));
		receive("release", "{\"action\": \"published\", \"release\": {\"tag_name\": \"v1\", \"draft\": true}, %s}".formatted(REPOSITORY));

		assertTrue(published.isEmpty());
	}

	private void receive(String event, String json) {
		byte[] body = json.getBytes(StandardCharsets.UTF_8);
		receiver.receive(new WebhookRequest(Map.of("X-Forgejo-Event", List.of(event),
				"X-Forgejo-Signature", List.of(WebhookSignature.sign(SECRET, body))), body));
	}

	private FeedEvent only() {
		assertEquals(1, published.size());
		return published.getFirst();
	}

	@SuppressWarnings("unchecked")
	private static ObjectProvider<ForgejoSettings> settings() {
		ObjectProvider<ForgejoSettings> settings = mock(ObjectProvider.class);
		when(settings.getObject()).thenReturn(new ForgejoSettings(SECRET));

		return settings;
	}
}
