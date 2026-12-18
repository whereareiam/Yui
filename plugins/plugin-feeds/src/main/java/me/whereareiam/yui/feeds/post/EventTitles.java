package me.whereareiam.yui.feeds.post;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.message.GeneratedPostMessages;
import me.whereareiam.yui.feeds.message.PostMessages;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The title of an event's post, by its kind and action: a short phrase and the subject, as GitHub's own posts in Discord
 * have them, without emoji. A push, star, fork or watch names its repository in brackets, as GitHub's do.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class EventTitles {
	private static final PostMessages MESSAGES = new GeneratedPostMessages();

	/**
	 * @param event an event
	 * @return its post's title
	 */
	static @NotNull Message of(@NotNull FeedEvent event) {
		String subject = subject(event);

		return switch (event.getKind()) {
			case RELEASE -> release(action(event), subject);
			case PUSH -> push(event);
			case PULL_REQUEST -> pullRequest(event, subject);
			case ISSUE -> issue(action(event), subject);
			case COMMENT -> comment(event);
			case STAR -> MESSAGES.star(event.getProject().getName());
			case FORK -> MESSAGES.fork(event.getProject().getName(), Objects.requireNonNullElse(event.getTitle(), "?"));
			case WATCH -> MESSAGES.watch(event.getProject().getName());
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

	private static EventAction action(FeedEvent event) {
		return Objects.requireNonNull(event.getAction(), "An event of a kind with actions has one");
	}

	private static Message release(EventAction action, String subject) {
		return action == EventAction.PRERELEASED ? MESSAGES.release().prereleased(subject) : MESSAGES.release().published(subject);
	}

	// A push is told by the repository's own name and the branch; a force-push by the commit the branch points to now.
	private static Message push(FeedEvent event) {
		String branch = Objects.requireNonNullElse(event.getBranch(), "?");
		if (action(event) == EventAction.FORCED)
			return MESSAGES.push().forced(branch, EventView.sha(Objects.requireNonNullElse(event.getHead(), "?")));

		String name = event.getProject().getName();

		return MESSAGES.push().pushed(name.substring(name.lastIndexOf('/') + 1), branch, event.getCommits().size());
	}

	private static Message pullRequest(FeedEvent event, String subject) {
		PostMessages.PullRequest texts = MESSAGES.pullRequest();

		return switch (action(event)) {
			case CLOSED -> texts.closed(subject);
			case REOPENED -> texts.reopened(subject);
			case MERGED -> merged(texts, event, subject);
			case APPROVED -> texts.approved(subject);
			case CHANGES_REQUESTED -> texts.changesRequested(subject);
			case REVIEWED -> texts.reviewed(subject);
			default -> texts.opened(subject);
		};
	}

	// A merged pull request names the branch it went into only when that is not the project's default one.
	private static Message merged(PostMessages.PullRequest texts, FeedEvent event, String subject) {
		String base = event.getBase();
		if (base == null || base.equals(event.getProject().getDefaultBranch())) return texts.merged(subject);

		return texts.mergedInto(subject, base);
	}

	// A comment is told by what it is on and that one's title, a commit by its id alone.
	private static Message comment(FeedEvent event) {
		PostMessages.Comment texts = MESSAGES.comment();
		String reference = Objects.requireNonNullElse(event.getReference(), "?");
		String title = Objects.requireNonNullElse(event.getTitle(), "");

		return switch (action(event)) {
			case ON_PULL_REQUEST -> texts.pullRequest(reference, title);
			case ON_DISCUSSION -> texts.discussion(reference, title);
			case ON_COMMIT -> texts.commit(reference);
			default -> texts.issue(reference, title);
		};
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
