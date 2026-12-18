package me.whereareiam.yui.feeds.source.forgejo;

import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.source.forgejo.model.ForgejoPayload;
import me.whereareiam.yui.feeds.source.forgejo.type.ForgejoAction;
import me.whereareiam.yui.feeds.source.forgejo.type.ForgejoEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Turns Forgejo's webhooks of conversations into Feeds' events: pull requests and their reviews, issues, and the
 * comments on both. Forgejo sends a review as {@code pull_request_approved}, {@code pull_request_rejected} or
 * {@code pull_request_comment}, and a comment on a pull request as {@code issue_comment} with {@code is_pull}.
 */
@Component
public class ForgejoConversations {
	/**
	 * @param event   the event, by Forgejo's name
	 * @param payload its body, with its repository
	 * @return the event, or null when Feeds posts nothing of it
	 */
	public @Nullable FeedEvent map(@NotNull ForgejoEvent event, @NotNull ForgejoPayload payload) {
		return switch (event) {
			case PULL_REQUEST -> subject(payload, payload.getPullRequest(), EventKind.PULL_REQUEST, pullRequestAction(payload));
			case PULL_REQUEST_APPROVED -> review(payload, EventAction.APPROVED);
			case PULL_REQUEST_REJECTED -> review(payload, EventAction.CHANGES_REQUESTED);
			case PULL_REQUEST_COMMENT -> review(payload, EventAction.REVIEWED);
			case ISSUES -> subject(payload, payload.getIssue(), EventKind.ISSUE, issueAction(payload.getAction()));
			case ISSUE_COMMENT -> comment(payload);
			default -> null;
		};
	}

	private static @Nullable EventAction pullRequestAction(ForgejoPayload payload) {
		boolean merged = payload.getPullRequest() != null && payload.getPullRequest().isMerged();

		return switch (payload.getAction()) {
			case OPENED -> EventAction.OPENED;
			case REOPENED -> EventAction.REOPENED;
			case CLOSED -> merged ? EventAction.MERGED : EventAction.CLOSED;
			default -> null;
		};
	}

	private static @Nullable EventAction issueAction(ForgejoAction action) {
		return switch (action) {
			case OPENED -> EventAction.OPENED;
			case CLOSED -> EventAction.CLOSED;
			case REOPENED -> EventAction.REOPENED;
			default -> null;
		};
	}

	private static @Nullable FeedEvent subject(
			ForgejoPayload payload,
			ForgejoPayload.@Nullable Subject subject,
			EventKind kind,
			@Nullable EventAction action
	) {
		if (subject == null || action == null) return null;

		return ForgejoEvents.base(payload, kind, action)
				.reference("#" + subject.getNumber())
				.title(subject.getTitle())
				.url(subject.getHtmlUrl())
				.summary(action == EventAction.OPENED ? subject.getBody() : null)
				.branch(subject.getHead() == null ? null : subject.getHead().ref())
				.base(subject.getBase() == null ? null : subject.getBase().ref())
				.labels(subject.getLabels().stream().map(ForgejoPayload.Label::name).filter(Objects::nonNull).toList())
				.build();
	}

	private static @Nullable FeedEvent review(ForgejoPayload payload, EventAction action) {
		ForgejoPayload.Subject pullRequest = payload.getPullRequest();
		if (pullRequest == null || payload.getAction() != ForgejoAction.REVIEWED) return null;

		return ForgejoEvents.base(payload, EventKind.PULL_REQUEST, action)
				.reference("#" + pullRequest.getNumber())
				.title(pullRequest.getTitle())
				.url(pullRequest.getHtmlUrl())
				.summary(payload.getReview() == null ? null : payload.getReview().content())
				.build();
	}

	private static @Nullable FeedEvent comment(ForgejoPayload payload) {
		ForgejoPayload.Subject issue = payload.getIssue();
		ForgejoPayload.Comment comment = payload.getComment();
		if (issue == null || comment == null || payload.getAction() != ForgejoAction.CREATED) return null;

		return ForgejoEvents.base(payload, EventKind.COMMENT, payload.isPull() ? EventAction.ON_PULL_REQUEST : EventAction.ON_ISSUE)
				.reference("#" + issue.getNumber())
				.title(issue.getTitle())
				.url(comment.htmlUrl())
				.summary(comment.body())
				.build();
	}
}
