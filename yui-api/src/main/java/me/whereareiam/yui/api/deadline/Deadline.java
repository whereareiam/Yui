package me.whereareiam.yui.api.deadline;

import lombok.Value;
import lombok.With;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

/**
 * A stored deadline: when it passes, Yui runs the {@link DeadlineAction} its {@link #action} names, with its subject.
 * Only ids are kept, never code, so a deadline outlives a restart and finds its action again.
 */
@Value
@With
public class Deadline {
	/**
	 * What the deadline is, unique among all deadlines, such as {@code conversation.quiet:123}; without {@code |} or
	 * {@code #}, at most 128 characters. A plugin's keys start with its id.
	 */
	@NotNull String key;

	/**
	 * The id of the action that runs when it passes, such as {@code conversation.quiet}; a plugin's starts with its id.
	 */
	@NotNull String action;

	/**
	 * What the action is about, such as a channel's id; at most 128 characters.
	 */
	@NotNull String subject;

	/**
	 * When it passes.
	 */
	@NotNull Instant dueAt;
}
