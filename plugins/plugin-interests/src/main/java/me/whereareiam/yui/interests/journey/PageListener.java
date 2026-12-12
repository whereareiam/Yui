package me.whereareiam.yui.interests.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.service.GroupPage;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * The menu and the buttons of the interests step's pages, which only the member whose onboarding it is may use.
 */
@Component
@RequiredArgsConstructor
public class PageListener {
	private final InteractionService interactions;
	private final JourneyService journeys;
	private final OnboardingPages pages;
	private final InterestsStep step;

	@ComponentListener(OnboardingPages.PICK)
	public void onPick(StringSelectInteractionEvent event) {
		event.deferEdit().queue();

		ComponentAttributes attributes = interactions.getAttributes(event);
		String group = attributes.get(GroupPage.GROUP).orElse(null);
		session(event).ifPresent(session -> {
			if (group != null) pages.pick(session.getParticipantId(), session.getId(), group, event.getValues());
		});
	}

	@ComponentListener(OnboardingPages.BACK)
	public void onBack(ButtonInteractionEvent event) {
		event.deferEdit().queue();

		session(event).ifPresent(session -> pages.back(session.getParticipantId(), session.getId()));
	}

	@ComponentListener(OnboardingPages.NEXT)
	public void onNext(ButtonInteractionEvent event) {
		event.deferEdit().queue();

		session(event).ifPresent(session -> pages.next(session.getParticipantId(), session.getId()).thenAccept(last -> {
			if (last) step.done(session.getParticipantId(), session.getId());
		}));
	}

	// The onboarding the component belongs to.
	private Optional<JourneySession<Object>> session(GenericComponentInteractionCreateEvent event) {
		String id = interactions.getAttributes(event).get(JourneyKeys.SESSION_ID).orElse(null);

		return journeys.findSession(id, Object.class);
	}
}
