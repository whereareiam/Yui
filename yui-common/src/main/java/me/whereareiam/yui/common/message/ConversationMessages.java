package me.whereareiam.yui.common.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/conversations.yml}: the warning before a conversation closes and its transcript's caption.
 */
@Messages("conversations")
public interface ConversationMessages {
	Close close();

	@Default("Transcript of the {purpose} conversation")
	Message transcript(String purpose);

	interface Close {
		@Default("Closing conversation")
		Message title();

		@Default("This conversation will be closed in *{seconds}* seconds.")
		Message description(long seconds);
	}
}
