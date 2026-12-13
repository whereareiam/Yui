package me.whereareiam.yui.api.deadline;

import lombok.AllArgsConstructor;
import lombok.Value;
import lombok.With;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * A stored deadline: when it passes, Yui runs the {@link DeadlineAction} its {@link #action} names, with its subject.
 * Only ids are kept, never code, so a deadline outlives a restart and finds its action again.
 */
@Value
@With
@AllArgsConstructor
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

	/**
	 * The id of the member whose answer to a {@link me.whereareiam.yui.api.deadline.prompt.Prompt} set it off, for its
	 * action to know who answered, such as who closed a ticket; null for a deadline that passed on its own time, a
	 * prompt's default action among them.
	 */
	@Nullable Long answerer;

	/**
	 * The value of the answer that set it off, such as the member a room was passed to: a button's value or the option
	 * chosen in a menu; null when the answer has none, and for a deadline that passed on its own time.
	 */
	@Nullable String answer;

	/**
	 * A deadline that passes on its own time, with no answerer.
	 *
	 * @param key     what it is
	 * @param action  the id of the action that runs when it passes
	 * @param subject what the action is about
	 * @param dueAt   when it passes
	 */
	public Deadline(@NotNull String key, @NotNull String action, @NotNull String subject, @NotNull Instant dueAt) {
		this(key, action, subject, dueAt, null, null);
	}
}
