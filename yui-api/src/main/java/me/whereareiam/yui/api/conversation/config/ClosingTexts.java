package me.whereareiam.yui.api.conversation.config;

import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * What the people of a conversation read before it closes on its own: the reminders of {@code close.remind}, and the
 * warning {@code warn} before the close with its Keep open button. Whoever opens a conversation may bring the texts of
 * its purpose in {@link ConversationOptions.Texts#getClosing()}; each text it leaves out, returning null, is Yui's own
 * of {@code messages/<locale>/conversations.yml}. Each is resolved in the language of the reader it is given.
 *
 * <pre>{@code
 * ClosingTexts quiz = new ClosingTexts() {
 *     public ClosingTexts.Text reminder(long reader, Instant closes, boolean last) {
 *         return new ClosingTexts.Text(texts.resolve(MESSAGES.title(), reader), texts.resolve(MESSAGES.left(), reader));
 *     }
 * };
 * conversations.open("quiz", List.of(member), ConversationOptions.builder()
 *         .texts(new ConversationOptions.Texts(name, null, quiz))
 *         .build());
 * }</pre>
 */
public interface ClosingTexts {
	/**
	 * @param reader who reads it, by user id: the first person the conversation is for
	 * @param closes when the conversation closes, or null when it reminds without closing
	 * @param last   whether it is the last reminder before the close
	 * @return a reminder, or null for Yui's own
	 */
	default @Nullable Text reminder(long reader, @Nullable Instant closes, boolean last) {
		return null;
	}

	/**
	 * @param reader  who reads it, by user id
	 * @param seconds how long before it closes
	 * @return the warning before the close, or null for Yui's own
	 */
	default @Nullable Text warning(long reader, long seconds) {
		return null;
	}

	/**
	 * @param reader who reads it, by user id
	 * @return the label of Keep open under the warning, or null for Yui's own
	 */
	default @Nullable String keepOpen(long reader) {
		return null;
	}

	/**
	 * A title and a description, as a reminder or the warning shows them.
	 */
	@Value
	class Text {
		@NotNull String title;
		@NotNull String description;
	}
}
