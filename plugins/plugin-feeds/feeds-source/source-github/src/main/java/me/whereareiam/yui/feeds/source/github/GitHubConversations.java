package me.whereareiam.yui.feeds.source.github;

import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.source.github.model.GitHubPayload;
import me.whereareiam.yui.feeds.source.github.type.GitHubAction;
import me.whereareiam.yui.feeds.source.github.type.GitHubEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Turns GitHub's webhooks of conversations into Feeds' events: pull requests and their reviews, issues, discussions,
 * and the comments on each and on commits.
 */
@Component
public class GitHubConversations {
	/**
	 * @param event   the event, by GitHub's name
	 * @param payload its body, with its repository
	 * @return the event, or null when Feeds posts nothing of it
	 */
	public @Nullable FeedEvent map(@NotNull GitHubEvent event, @NotNull GitHubPayload payload) {
		return switch (event) {
			case PULL_REQUEST -> subject(payload, payload.getPullRequest(), EventKind.PULL_REQUEST, pullRequestAction(payload));
			case PULL_REQUEST_REVIEW -> review(payload);
			case ISSUES -> subject(payload, payload.getIssue(), EventKind.ISSUE, issueAction(payload.getAction()));
			case DISCUSSION -> discussion(payload);
			case PULL_REQUEST_REVIEW_COMMENT -> comment(payload, payload.getPullRequest(), EventAction.ON_PULL_REQUEST);
			case ISSUE_COMMENT -> issueComment(payload);
			case DISCUSSION_COMMENT -> comment(payload, payload.getDiscussion(), EventAction.ON_DISCUSSION);
			case COMMIT_COMMENT -> commitComment(payload);
			default -> null;
		};
	}

	private static @Nullable EventAction pullRequestAction(GitHubPayload payload) {
		boolean merged = payload.getPullRequest() != null && payload.getPullRequest().isMerged();

		return switch (payload.getAction()) {
			case OPENED -> EventAction.OPENED;
			case REOPENED -> EventAction.REOPENED;
			case CLOSED -> merged ? EventAction.MERGED : EventAction.CLOSED;
			default -> null;
		};
	}

	private static @Nullable EventAction issueAction(GitHubAction action) {
		return switch (action) {
			case OPENED -> EventAction.OPENED;
			case CLOSED -> EventAction.CLOSED;
			case REOPENED -> EventAction.REOPENED;
			default -> null;
		};
	}

	private static @Nullable FeedEvent subject(
			GitHubPayload payload,
			GitHubPayload.@Nullable Subject subject,
			EventKind kind,
			@Nullable EventAction action
	) {
		if (subject == null || action == null) return null;

		return GitHubEvents.base(payload, kind, action)
				.reference("#" + subject.getNumber())
				.title(subject.getTitle())
				.url(subject.getHtmlUrl())
				.summary(action == EventAction.OPENED ? subject.getBody() : null)
				.branch(subject.getHead() == null ? null : subject.getHead().ref())
				.base(subject.getBase() == null ? null : subject.getBase().ref())
				.labels(labels(subject))
				.build();
	}

	private static @Nullable FeedEvent review(GitHubPayload payload) {
		GitHubPayload.Subject pullRequest = payload.getPullRequest();
		GitHubPayload.Review review = payload.getReview();
		if (pullRequest == null || review == null || review.state() == null || payload.getAction() != GitHubAction.SUBMITTED) return null;

		EventAction action = switch (review.state()) {
			case APPROVED -> EventAction.APPROVED;
			case CHANGES_REQUESTED -> EventAction.CHANGES_REQUESTED;
			default -> EventAction.REVIEWED;
		};

		return GitHubEvents.base(payload, EventKind.PULL_REQUEST, action)
				.reference("#" + pullRequest.getNumber())
				.title(pullRequest.getTitle())
				.url(review.htmlUrl())
				.summary(review.body())
				.build();
	}

	private static @Nullable FeedEvent discussion(GitHubPayload payload) {
		GitHubPayload.Subject discussion = payload.getDiscussion();
		EventAction action = switch (payload.getAction()) {
			case CREATED -> EventAction.CREATED;
			case ANSWERED -> EventAction.ANSWERED;
			default -> null;
		};
		if (discussion == null || action == null) return null;

		GitHubPayload.Comment answer = payload.getAnswer();

		return GitHubEvents.base(payload, EventKind.DISCUSSION, action)
				.reference("#" + discussion.getNumber())
				.title(discussion.getTitle())
				.url(discussion.getHtmlUrl())
				.summary(action == EventAction.ANSWERED && answer != null ? answer.body() : discussion.getBody())
				.labels(labels(discussion))
				.build();
	}

	private static List<String> labels(GitHubPayload.Subject subject) {
		return subject.getLabels().stream().map(GitHubPayload.Label::name).filter(Objects::nonNull).toList();
	}

	private static @Nullable FeedEvent issueComment(GitHubPayload payload) {
		GitHubPayload.Subject issue = payload.getIssue();
		if (issue == null) return null;

		return comment(payload, issue, issue.getPullRequest() == null ? EventAction.ON_ISSUE : EventAction.ON_PULL_REQUEST);
	}

	private static @Nullable FeedEvent comment(GitHubPayload payload, GitHubPayload.@Nullable Subject subject, EventAction on) {
		if (subject == null) return null;

		return comment(payload, on, "#" + subject.getNumber(), subject.getTitle());
	}

	private static @Nullable FeedEvent commitComment(GitHubPayload payload) {
		String commit = payload.getComment() == null ? null : payload.getComment().commitId();
		if (commit == null) return null;

		return comment(payload, EventAction.ON_COMMIT, commit.substring(0, Math.min(7, commit.length())), null);
	}

	private static @Nullable FeedEvent comment(GitHubPayload payload, EventAction on, String reference, @Nullable String title) {
		GitHubPayload.Comment comment = payload.getComment();
		if (comment == null || payload.getAction() != GitHubAction.CREATED) return null;

		return GitHubEvents.base(payload, EventKind.COMMENT, on)
				.reference(reference)
				.title(title)
				.url(comment.htmlUrl())
				.summary(comment.body())
				.build();
	}
}
