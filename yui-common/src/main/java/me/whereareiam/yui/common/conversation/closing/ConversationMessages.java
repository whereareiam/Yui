package me.whereareiam.yui.common.conversation.closing;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/conversations.yml}: the reminders and the warning before a conversation closes, with its
 * Keep open button, and its transcript's caption.
 */
@Messages("conversations")
public interface ConversationMessages {
	@NotNull Close close();

	@Default("Transcript of the {purpose} conversation")
	@NotNull Message transcript(@NotNull String purpose);

	interface Close {
		@Default("Closing conversation")
		@NotNull Message title();

		@Default("This conversation will be closed in *{seconds}* seconds. Write here or press Keep open to keep it.")
		@NotNull Message description(long seconds);

		@Default("Keep open")
		@NotNull Message keepOpen();

		@NotNull Reminder reminder();
	}

	/**
	 * Posted after each quiet time of {@code close.remind}.
	 */
	interface Reminder {
		@Default("Still there?")
		@NotNull Message title();

		@Default("{mention}, this conversation is waiting for you.")
		@NotNull Message description(@NotNull String mention);

		@Default("{mention}, this conversation is waiting for you. It closes {deadline} unless someone answers.")
		@NotNull Message closes(@NotNull String mention, @NotNull String deadline);
	}
}
