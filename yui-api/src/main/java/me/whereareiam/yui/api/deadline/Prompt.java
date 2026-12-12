package me.whereareiam.yui.api.deadline;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/**
 * A question Yui asks in a channel, on a deadline: its answers are buttons under it, each running an action, and when
 * nobody answers by {@link #dueAt}, the default action runs. Reminders may come before. The texts are resolved by
 * whoever asks, in the reader's language; Yui keeps them with the prompt, so it outlives a restart.
 *
 * <pre>{@code
 * prompts.ask(Prompt.builder()
 *         .key("rooms:idle.123")
 *         .channel(123L)
 *         .subject("123")
 *         .dueAt(lastMessage.plus(idle))
 *         .defaultAction("rooms:close")
 *         .question(new Prompt.Question(title, description, List.of(new Prompt.Answer(keepLabel, "rooms:keep")),
 *                 lastMessage.plus(idle).minus(warn)))
 *         .reminder(new Prompt.Reminder(lastMessage.plus(idle).minus(Duration.ofHours(1)), stillThere, closesSoon))
 *         .build());
 * }</pre>
 */
@Value
@Builder(toBuilder = true)
public class Prompt {
	/**
	 * What it is, unique among all prompts and deadlines, since it is its deadline's key too; without {@code |},
	 * {@code #} or {@code /}, at most 64 characters, as its buttons carry it. A plugin's keys start with its id.
	 */
	@NotNull String key;

	/**
	 * Where it is asked, a channel or thread Yui can write in, by id.
	 */
	long channel;

	/**
	 * What the answers are about, handed to their actions; at most 128 characters.
	 */
	@NotNull String subject;

	/**
	 * When the default action runs, unless someone answered.
	 */
	@NotNull Instant dueAt;

	/**
	 * The id of the {@link DeadlineAction} that runs at {@link #dueAt}; without one, the prompt just ends then.
	 */
	@Nullable String defaultAction;

	/**
	 * The question with its answers; without one, the prompt only reminds.
	 */
	@Nullable Question question;

	/**
	 * Posted in the channel at their times, up to {@link #dueAt}; after a restart only the latest one that is due.
	 */
	@Singular
	@NotNull List<Reminder> reminders;

	/**
	 * The question, as a warning with its answers as buttons under it, taken back once the prompt ends.
	 */
	@Value
	public static class Question {
		@NotNull String title;
		@NotNull String description;

		/**
		 * The answers, in order; an answer ends the prompt and runs its action.
		 */
		@NotNull List<Answer> answers;

		/**
		 * When it is posted; at once without one.
		 */
		@Nullable Instant asksAt;
	}

	/**
	 * One answer: its button's label and the id of the {@link DeadlineAction} it runs.
	 */
	@Value
	public static class Answer {
		@NotNull String label;
		@NotNull String action;
	}

	/**
	 * A reminder, posted as an information at its time.
	 */
	@Value
	public static class Reminder {
		@NotNull Instant at;
		@NotNull String title;
		@NotNull String description;
	}
}
