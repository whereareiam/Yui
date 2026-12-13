package me.whereareiam.yui.api.deadline.prompt;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.List;

/**
 * A question Yui asks in a channel, on a deadline: its answers are buttons and menus under it, each running an action,
 * and when nobody answers by {@link #dueAt}, the default action runs. Only its {@link Answerers} may press an answer; anyone
 * else reads Yui's one refusal. Reminders may come before. The texts are resolved by whoever asks, in the reader's
 * language; Yui keeps them with the prompt, and who may answer, so it outlives a restart.
 *
 * <pre>{@code
 * prompts.ask(Prompt.builder()
 *         .key("rooms:idle.123")
 *         .channel(123L)
 *         .subject("123")
 *         .dueAt(lastMessage.plus(idle))
 *         .defaultAction("rooms:close")
 *         .question(new Prompt.Question(title, description, List.of(Prompt.Answer.button(keepLabel, "rooms:keep")),
 *                 Answerers.check("rooms:guests"), lastMessage.plus(idle).minus(warn)))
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
	 * What the answers are about, handed to their actions as their {@link Deadline}'s subject; at most 128 characters.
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
	 * The question, as a warning with its answers under it, taken back once the prompt ends.
	 */
	@Value
	public static class Question {
		@NotNull String title;
		@NotNull String description;

		/**
		 * The answers, in order; an answer ends the prompt and runs its action, which learns who answered from its
		 * {@link Deadline#getAnswerer()} and the value they chose from its {@link Deadline#getAnswer()}.
		 */
		@NotNull List<Answer> answers;

		/**
		 * Who may press the answers; anyone else reads Yui's refusal, and the prompt carries on.
		 */
		@NotNull Answerers answerers;

		/**
		 * When it is posted; at once without one.
		 */
		@Nullable Instant asksAt;
	}

	/**
	 * One answer, drawn under the question in the order of the answers: a button, or a menu of options. Buttons that
	 * follow one another share a row, up to five; a menu takes a row of its own, and a question has at most five rows.
	 * Choosing one ends the prompt and runs its action with the value chosen, as its {@link Deadline#getAnswer()}.
	 *
	 * <pre>{@code
	 * List.of(
	 *         Prompt.Answer.button(keep, "rooms:keep"),
	 *         Prompt.Answer.menu(passTo, "rooms:pass-to", List.of(
	 *                 Prompt.Answer.option("Tomo", "789"),
	 *                 Prompt.Answer.option("Ren", "790"))));
	 * }</pre>
	 */
	public sealed interface Answer permits Answer.Button, Answer.Menu {
		/**
		 * The most options of a menu, as Discord allows.
		 */
		int MOST_OPTIONS = 25;

		/**
		 * @return the id of the {@link DeadlineAction} it runs
		 */
		@NotNull String getAction();

		/**
		 * @param label  the button's label, at most 80 characters
		 * @param action the id of the action it runs
		 * @return a button whose action gets no value
		 */
		static @NotNull Answer button(@NotNull String label, @NotNull String action) {
			return new Button(label, action, null);
		}

		/**
		 * @param label  the button's label, at most 80 characters
		 * @param action the id of the action it runs
		 * @param value  what its action gets as {@link Deadline#getAnswer()}, at most 100 characters
		 * @return a button that hands its action a value
		 */
		static @NotNull Answer button(@NotNull String label, @NotNull String action, @NotNull String value) {
			return new Button(label, action, value);
		}

		/**
		 * @param placeholder what the menu shows before an option is chosen, at most 80 characters
		 * @param action      the id of the action the chosen option runs
		 * @param options     the options, in order, from 1 to {@link #MOST_OPTIONS}
		 * @return a menu whose chosen option's value its action gets
		 * @throws IllegalArgumentException when there are no options or too many
		 */
		static @NotNull Answer menu(@NotNull String placeholder, @NotNull String action, @NotNull List<Option> options) {
			if (options.isEmpty() || options.size() > MOST_OPTIONS)
				throw new IllegalArgumentException("A menu answer has 1 to " + MOST_OPTIONS + " options, not " + options.size());

			return new Menu(placeholder, action, List.copyOf(options));
		}

		/**
		 * @param label the option's label, at most 100 characters
		 * @param value what the menu's action gets as {@link Deadline#getAnswer()} when it is chosen, at most 100
		 *              characters
		 * @return the option
		 */
		static @NotNull Option option(@NotNull String label, @NotNull String value) {
			return new Option(label, value);
		}

		/**
		 * A button.
		 */
		@Value
		class Button implements Answer {
			@NotNull String label;
			@NotNull String action;

			/**
			 * What its action gets as {@link Deadline#getAnswer()}; none for a button that needs none.
			 */
			@Nullable String value;
		}

		/**
		 * A menu of options, one of which is chosen.
		 */
		@Value
		class Menu implements Answer {
			@NotNull String placeholder;
			@NotNull String action;
			@NotNull List<Option> options;
		}

		/**
		 * An option of a menu.
		 */
		@Value
		class Option {
			@NotNull String label;
			@NotNull String value;
		}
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
