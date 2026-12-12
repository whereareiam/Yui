package me.whereareiam.yui.common.conversation.closing;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.config.ClosingTexts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.common.message.ConversationMessages;
import me.whereareiam.yui.common.message.GeneratedConversationMessages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Yui's own {@link ClosingTexts}, of {@code messages/<locale>/conversations.yml}: what a conversation whose purpose
 * brought no texts of its own reads before it closes.
 */
@Component
@RequiredArgsConstructor
public class DefaultClosingTexts implements ClosingTexts {
	private static final ConversationMessages.Close MESSAGES = new GeneratedConversationMessages().close();

	private final @NotNull TextService texts;

	@Override
	public @NotNull Text reminder(long reader, @Nullable Instant closes, boolean last) {
		String mention = "<@" + reader + ">";
		String description = closes == null
				? texts.resolve(MESSAGES.reminder().description(mention), reader)
				: texts.resolve(MESSAGES.reminder().closes(mention, "<t:" + closes.getEpochSecond() + ":R>"), reader);

		return new Text(texts.resolve(MESSAGES.reminder().title(), reader), description);
	}

	@Override
	public @NotNull Text warning(long reader, long seconds) {
		return new Text(texts.resolve(MESSAGES.title(), reader), texts.resolve(MESSAGES.description(seconds), reader));
	}

	@Override
	public @NotNull String keepOpen(long reader) {
		return texts.resolve(MESSAGES.keepOpen(), reader);
	}
}
