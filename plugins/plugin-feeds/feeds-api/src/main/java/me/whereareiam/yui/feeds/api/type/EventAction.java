package me.whereareiam.yui.feeds.api.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;

/**
 * What happened to the subject of an {@link EventKind}, such as a pull request {@code merged}, written after its kind in
 * a route's {@code events}: {@code pull_request.merged}. Which actions a kind has is {@link EventKind#getActions()}.
 */
@Getter
@RequiredArgsConstructor
public enum EventAction {
	/**
	 * A release that is not marked as a pre-release.
	 */
	PUBLISHED("published"),
	/**
	 * A release marked as a pre-release, or a beta or alpha version.
	 */
	PRERELEASED("prereleased"),
	/**
	 * Commits pushed onto a branch.
	 */
	PUSHED("pushed"),
	/**
	 * A branch force-pushed, its history rewritten.
	 */
	FORCED("forced"),
	OPENED("opened"),
	CLOSED("closed"),
	REOPENED("reopened"),
	MERGED("merged"),
	/**
	 * A review that approves a pull request.
	 */
	APPROVED("approved"),
	/**
	 * A review that asks for changes.
	 */
	CHANGES_REQUESTED("changes_requested"),
	/**
	 * A review that only comments.
	 */
	REVIEWED("reviewed"),
	/**
	 * A discussion started.
	 */
	CREATED("created"),
	/**
	 * A discussion's question answered.
	 */
	ANSWERED("answered"),
	/**
	 * A comment on an issue.
	 */
	ON_ISSUE("issue"),
	/**
	 * A comment on a pull request or on its code.
	 */
	ON_PULL_REQUEST("pull_request"),
	/**
	 * A comment on a commit.
	 */
	ON_COMMIT("commit"),
	/**
	 * A comment in a discussion.
	 */
	ON_DISCUSSION("discussion");

	/**
	 * How a route's {@code events} writes it.
	 */
	private final @NotNull String key;

	/**
	 * @param key how a route's {@code events} writes an action
	 * @return the action
	 */
	public static @NotNull Optional<EventAction> of(@NotNull String key) {
		return Arrays.stream(values()).filter(action -> action.key.equals(key)).findFirst();
	}
}
