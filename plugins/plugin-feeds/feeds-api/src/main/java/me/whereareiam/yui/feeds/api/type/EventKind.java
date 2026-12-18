package me.whereareiam.yui.feeds.api.type;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * What a source received, in the words every source shares, so that a route names {@code release} whether GitHub,
 * Forgejo or Modrinth sent it.
 */
@Getter
public enum EventKind {
	RELEASE("release", EnumSet.of(EventAction.PUBLISHED, EventAction.PRERELEASED)),
	/**
	 * Commits pushed to a branch, or a branch force-pushed, one event for the whole push.
	 */
	PUSH("push", EnumSet.of(EventAction.PUSHED, EventAction.FORCED)),
	PULL_REQUEST("pull_request", EnumSet.of(EventAction.OPENED, EventAction.CLOSED, EventAction.MERGED, EventAction.REOPENED,
			EventAction.APPROVED, EventAction.CHANGES_REQUESTED, EventAction.REVIEWED)),
	ISSUE("issue", EnumSet.of(EventAction.OPENED, EventAction.CLOSED, EventAction.REOPENED)),
	COMMENT("comment", EnumSet.of(EventAction.ON_ISSUE, EventAction.ON_PULL_REQUEST, EventAction.ON_COMMIT,
			EventAction.ON_DISCUSSION)),
	STAR("star", EnumSet.noneOf(EventAction.class)),
	FORK("fork", EnumSet.noneOf(EventAction.class)),
	WATCH("watch", EnumSet.noneOf(EventAction.class)),
	DISCUSSION("discussion", EnumSet.of(EventAction.CREATED, EventAction.ANSWERED)),
	/**
	 * A run of a workflow, such as a build, that failed.
	 */
	WORKFLOW_FAILED("workflow_failed", EnumSet.noneOf(EventAction.class)),
	/**
	 * A new entry of a news feed, RSS or Atom.
	 */
	ENTRY("entry", EnumSet.noneOf(EventAction.class));

	/**
	 * How a route's {@code events} writes it.
	 */
	private final @NotNull String key;

	/**
	 * The actions an event of the kind comes with; none for a kind that has one sort of event.
	 */
	private final @NotNull Set<EventAction> actions;

	EventKind(@NotNull String key, @NotNull Set<EventAction> actions) {
		this.key = key;
		this.actions = Set.copyOf(actions);
	}

	/**
	 * @param key how a route's {@code events} writes a kind
	 * @return the kind
	 */
	public static @NotNull Optional<EventKind> of(@NotNull String key) {
		return Arrays.stream(values()).filter(kind -> kind.key.equals(key)).findFirst();
	}
}
