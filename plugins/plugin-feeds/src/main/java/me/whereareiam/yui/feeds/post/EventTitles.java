package me.whereareiam.yui.feeds.post;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.message.ActivityMessages;
import me.whereareiam.yui.feeds.message.PostMessages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Resolves the kind and action once. Each title names the corresponding text in both message catalogues.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EventTitles {
	private static final Map<Event, Title> TITLES = index();

	static @NotNull Title of(@NotNull FeedEvent event) {
		Event key = new Event(event.getKind(), event.getAction());
		Title title = TITLES.get(key);
		if (title == null) throw new IllegalArgumentException("No feed title for " + key);

		return title;
	}

	private static Map<Event, Title> index() {
		Map<Event, Title> titles = new HashMap<>();
		for (Title title : Title.values()) {
			for (Event event : title.events) {
				if (titles.put(event, title) != null) throw new IllegalStateException("Duplicate feed title for " + event);
			}
		}

		return Map.copyOf(titles);
	}

	/**
	 * @return the reference and name together, or the project name when neither is known
	 */
	static @NotNull String subject(@NotNull FeedEvent event) {
		String subject = Stream.of(event.getReference(), event.getTitle())
				.filter(Objects::nonNull)
				.collect(Collectors.joining(" "));

		return subject.isEmpty() ? event.getProject().getName() : subject;
	}

	private record Event(@NotNull EventKind kind, @Nullable EventAction action) {
	}

	/**
	 * Each action selects a message from each presentation's catalogue, with the arguments that message takes.
	 */
	@RequiredArgsConstructor
	public enum Title {
		RELEASED(events(EventKind.RELEASE, EventAction.PUBLISHED),
				named((texts, subject) -> texts.release().published(subject)), named(ActivityMessages::released)),
		PRERELEASED(events(EventKind.RELEASE, EventAction.PRERELEASED),
				named((texts, subject) -> texts.release().prereleased(subject)), named(ActivityMessages::prereleased)),
		PUSH(events(EventKind.PUSH), Title::push, (texts, event) -> texts.push(event.getCommits().size())),

		PR_OPENED(events(EventKind.PULL_REQUEST, EventAction.OPENED),
				named((texts, subject) -> texts.pullRequest().opened(subject)), reference(ActivityMessages::openedPr)),
		PR_CLOSED(events(EventKind.PULL_REQUEST, EventAction.CLOSED),
				named((texts, subject) -> texts.pullRequest().closed(subject)), reference(ActivityMessages::closedPr)),
		PR_REOPENED(events(EventKind.PULL_REQUEST, EventAction.REOPENED),
				named((texts, subject) -> texts.pullRequest().reopened(subject)), reference(ActivityMessages::reopenedPr)),
		PR_MERGED(events(EventKind.PULL_REQUEST, EventAction.MERGED),
				Title::merge, reference(ActivityMessages::mergedPr)),
		PR_APPROVED(events(EventKind.PULL_REQUEST, EventAction.APPROVED),
				named((texts, subject) -> texts.pullRequest().approved(subject)), reference(ActivityMessages::approvedPr)),
		PR_CHANGES_REQUESTED(events(EventKind.PULL_REQUEST, EventAction.CHANGES_REQUESTED),
				named((texts, subject) -> texts.pullRequest().changesRequested(subject)), reference(ActivityMessages::changesRequested)),
		PR_REVIEWED(events(EventKind.PULL_REQUEST, EventAction.REVIEWED),
				named((texts, subject) -> texts.pullRequest().reviewed(subject)), reference(ActivityMessages::reviewedPr)),

		ISSUE_OPENED(events(EventKind.ISSUE, EventAction.OPENED),
				named((texts, subject) -> texts.issue().opened(subject)), reference(ActivityMessages::openedIssue)),
		ISSUE_CLOSED(events(EventKind.ISSUE, EventAction.CLOSED),
				named((texts, subject) -> texts.issue().closed(subject)), reference(ActivityMessages::closedIssue)),
		ISSUE_REOPENED(events(EventKind.ISSUE, EventAction.REOPENED),
				named((texts, subject) -> texts.issue().reopened(subject)), reference(ActivityMessages::reopenedIssue)),
		DISCUSSION_STARTED(events(EventKind.DISCUSSION, EventAction.CREATED),
				named((texts, subject) -> texts.discussion().created(subject)), reference(ActivityMessages::startedDiscussion)),
		DISCUSSION_ANSWERED(events(EventKind.DISCUSSION, EventAction.ANSWERED),
				named((texts, subject) -> texts.discussion().answered(subject)), reference(ActivityMessages::answeredDiscussion)),

		COMMENT(events(EventKind.COMMENT, EventAction.ON_ISSUE, EventAction.ON_PULL_REQUEST,
				EventAction.ON_COMMIT, EventAction.ON_DISCUSSION),
				named(PostMessages::comment), reference(ActivityMessages::comment)),
		STAR(events(EventKind.STAR), (texts, event) -> texts.star(), (texts, event) -> texts.star()),
		FORK(events(EventKind.FORK), (texts, event) -> texts.fork(), (texts, event) -> texts.fork()),
		WATCH(events(EventKind.WATCH), (texts, event) -> texts.watch(), (texts, event) -> texts.watch()),
		WORKFLOW_FAILED(events(EventKind.WORKFLOW_FAILED), named(PostMessages::workflowFailed), named(ActivityMessages::failed)),
		ENTRY(events(EventKind.ENTRY), named(PostMessages::entry), named(ActivityMessages::entry));

		private final List<Event> events;
		private final BiFunction<PostMessages, FeedEvent, Message> project;
		private final BiFunction<ActivityMessages, FeedEvent, Message> activity;

		public @NotNull Message project(@NotNull PostMessages messages, @NotNull FeedEvent event) {
			return project.apply(messages, event);
		}

		public @NotNull Message activity(@NotNull ActivityMessages messages, @NotNull FeedEvent event) {
			return activity.apply(messages, event);
		}

		private static List<Event> events(EventKind kind, EventAction... actions) {
			if (actions.length == 0) return List.of(new Event(kind, null));

			return Stream.of(actions).map(action -> new Event(kind, action)).toList();
		}

		private static Message push(PostMessages texts, FeedEvent event) {
			return texts.push(event.getCommits().size(), Objects.requireNonNullElse(event.getBranch(), "?"));
		}

		private static Message merge(PostMessages texts, FeedEvent event) {
			String reference = Objects.requireNonNullElse(event.getReference(), event.getProject().getName());
			PostMessages.PullRequest request = texts.pullRequest();
			return event.getBase() == null ? request.merged(reference) : request.mergedInto(reference, event.getBase());
		}

		private static <T> BiFunction<T, FeedEvent, Message> named(BiFunction<T, String, Message> text) {
			return (messages, event) -> text.apply(messages, subject(event));
		}

		private static BiFunction<ActivityMessages, FeedEvent, Message> reference(BiFunction<ActivityMessages, String, Message> text) {
			return (messages, event) -> text.apply(messages, Objects.requireNonNullElseGet(event.getReference(), () -> subject(event)));
		}
	}
}
