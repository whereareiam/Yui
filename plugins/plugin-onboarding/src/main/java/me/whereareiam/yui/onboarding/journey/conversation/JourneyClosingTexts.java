package me.whereareiam.yui.onboarding.journey.conversation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.config.ClosingTexts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * The reminders of an onboarding conversation, in Onboarding's own words of {@code journey.yml}: they point to the
 * step's message, and the last names the deadline when one follows. Its warning stays Yui's own.
 */
@Component
@RequiredArgsConstructor
public class JourneyClosingTexts implements ClosingTexts {
	private static final JourneyMessages.Reminder MESSAGES = new GeneratedJourneyMessages().reminder();

	private final TextService texts;

	@Override
	public @NotNull Text reminder(long reader, @Nullable Instant closes, boolean last) {
		String mention = "<@" + reader + ">";
		String description = last && closes != null
				? texts.resolve(MESSAGES.last(mention, "<t:" + closes.getEpochSecond() + ":R>"), reader)
				: texts.resolve(MESSAGES.description(mention), reader);

		return new Text(texts.resolve(MESSAGES.title(), reader), description);
	}
}
