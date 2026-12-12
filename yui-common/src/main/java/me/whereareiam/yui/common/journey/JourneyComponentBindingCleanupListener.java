package me.whereareiam.yui.common.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.journey.session.JourneySessionRemovedEvent;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.service.InteractionService;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Unbinds the components a journey session's steps showed once the session is removed, so a click on an old
 * message finds no journey.
 */
@Component
@RequiredArgsConstructor
public class JourneyComponentBindingCleanupListener {
	private final @NotNull InteractionService interactions;

	@EventListener
	public void onSessionRemoved(@NotNull JourneySessionRemovedEvent event) {
		String sessionId = event.getSession().getId();
		interactions.unbindAllByAttribute(JourneyKeys.SESSION_ID, sessionId);
	}
}
