package me.whereareiam.yui.feeds.post;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.message.ActivityMessages;
import me.whereareiam.yui.feeds.message.GeneratedActivityMessages;
import me.whereareiam.yui.feeds.message.GeneratedPostMessages;
import me.whereareiam.yui.feeds.message.PostMessages;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The title of an event's post, by its kind and action.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class EventTitles {
	private static final PostMessages MESSAGES = new GeneratedPostMessages();
	private static final ActivityMessages ACTIVITY = new GeneratedActivityMessages();

	/**
	 * @param event an event
	 * @return its post's title
	 */
	static @NotNull Message of(@NotNull FeedEvent event) {
		if (event.getSource().getHeading() == FeedSource.Heading.SENDER) return activity(event);

		String subject = subject(event);

		return switch (event.getKind()) {
			case RELEASE -> release(action(event), subject);
			case PUSH -> MESSAGES.push(event.getCommits().size(), Objects.requireNonNullElse(event.getBranch(), "?"));
			case PULL_REQUEST -> pullRequest(event, subject);
			case ISSUE -> issue(action(event), subject);
			case COMMENT -> MESSAGES.comment(subject);
			case STAR -> MESSAGES.star();
			case FORK -> MESSAGES.fork();
			case WATCH -> MESSAGES.watch();
			case DISCUSSION -> discussion(action(event), subject);
			case WORKFLOW_FAILED -> MESSAGES.workflowFailed(subject);
			case ENTRY -> MESSAGES.entry(subject);
		};
	}

	/**
	 * @param event an event
	 * @return how the service refers to its subject and its title, {@code #42 Add feeds}, or the project's name without
	 * either
	 */
	static @NotNull String subject(@NotNull FeedEvent event) {
		String subject = Stream.of(event.getReference(), event.getTitle())
				.filter(Objects::nonNull)
				.collect(Collectors.joining(" "));

		return subject.isEmpty() ? event.getProject().getName() : subject;
	}

	private static Message activity(FeedEvent event) {
		String subject = subject(event);
		String reference = Objects.requireNonNullElse(event.getReference(), subject);

		return switch (event.getKind()) {
			case PUSH -> ACTIVITY.push(event.getCommits().size());
			case PULL_REQUEST -> switch (action(event)) {
				case CLOSED -> ACTIVITY.closedPr(reference);
				case REOPENED -> ACTIVITY.reopenedPr(reference);
				case MERGED -> ACTIVITY.mergedPr(reference);
				case APPROVED -> ACTIVITY.approvedPr(reference);
				case CHANGES_REQUESTED -> ACTIVITY.changesRequested(reference);
				case REVIEWED -> ACTIVITY.reviewedPr(reference);
				default -> ACTIVITY.openedPr(reference);
			};
			case ISSUE -> switch (action(event)) {
				case CLOSED -> ACTIVITY.closedIssue(reference);
				case REOPENED -> ACTIVITY.reopenedIssue(reference);
				default -> ACTIVITY.openedIssue(reference);
			};
			case RELEASE -> action(event) == EventAction.PRERELEASED ? ACTIVITY.prereleased(subject) : ACTIVITY.released(subject);
			case DISCUSSION -> action(event) == EventAction.ANSWERED
					? ACTIVITY.answeredDiscussion(reference) : ACTIVITY.startedDiscussion(reference);
			case COMMENT -> ACTIVITY.comment(reference);
			case STAR -> ACTIVITY.star();
			case FORK -> ACTIVITY.fork();
			case WATCH -> ACTIVITY.watch();
			case WORKFLOW_FAILED -> ACTIVITY.failed(subject);
			case ENTRY -> ACTIVITY.entry(subject);
		};
	}

	private static EventAction action(FeedEvent event) {
		return Objects.requireNonNull(event.getAction(), "An event of a kind with actions has one");
	}

	private static Message release(EventAction action, String subject) {
		return action == EventAction.PRERELEASED ? MESSAGES.release().prereleased(subject) : MESSAGES.release().published(subject);
	}

	private static Message pullRequest(FeedEvent event, String subject) {
		PostMessages.PullRequest texts = MESSAGES.pullRequest();

		return switch (action(event)) {
			case CLOSED -> texts.closed(subject);
			case REOPENED -> texts.reopened(subject);
			case MERGED -> merged(texts, event);
			case APPROVED -> texts.approved(subject);
			case CHANGES_REQUESTED -> texts.changesRequested(subject);
			case REVIEWED -> texts.reviewed(subject);
			default -> texts.opened(subject);
		};
	}

	// A merged pull request is told by its number and the branch it went into; its title is the post's text.
	private static Message merged(PostMessages.PullRequest texts, FeedEvent event) {
		String reference = Objects.requireNonNullElse(event.getReference(), event.getProject().getName());

		return event.getBase() == null ? texts.merged(reference) : texts.mergedInto(reference, event.getBase());
	}

	private static Message issue(EventAction action, String subject) {
		PostMessages.Issue texts = MESSAGES.issue();

		return switch (action) {
			case CLOSED -> texts.closed(subject);
			case REOPENED -> texts.reopened(subject);
			default -> texts.opened(subject);
		};
	}

	private static Message discussion(EventAction action, String subject) {
		return action == EventAction.ANSWERED ? MESSAGES.discussion().answered(subject) : MESSAGES.discussion().created(subject);
	}
}
