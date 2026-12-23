package me.whereareiam.yui.onboarding.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Turns a click on a step's message into a signal for the member's journey. The buttons are the member's alone, so
 * staff in the conversation are refused, and stale buttons change nothing.
 */
@Component
@RequiredArgsConstructor
public class JourneyButtons {
	private final InteractionService interactions;
	private final LanguagePicker picker;
	private final JourneyService journeys;

	@ComponentListener("language")
	public void onLanguage(@NotNull ButtonInteractionEvent event) {
		DiscordLocale language = picker.picked(event).orElse(null);
		if (language == null) {
			event.deferEdit().queue();
			return;
		}

		signal(event, Choice.LANGUAGE.signal().attribute(Choice.LOCALE, language.getLocale()));
	}

	@ComponentListener("continue")
	public void onContinue(@NotNull ButtonInteractionEvent event) {
		signal(event, Choice.CONTINUE.signal());
	}

	private void signal(ButtonInteractionEvent event, JourneySignal.Builder signal) {
		event.deferEdit().queue();

		String session = interactions.getAttributes(event).get(JourneyKeys.SESSION_ID).orElse(null);
		JourneySession<OnboardingState> found = journeys.findSession(session, OnboardingState.class).orElse(null);
		if (found == null) return;

		journeys.signal(found.getId(), OnboardingState.class, signal.actorId(event.getUser().getIdLong()).build());
	}
}
