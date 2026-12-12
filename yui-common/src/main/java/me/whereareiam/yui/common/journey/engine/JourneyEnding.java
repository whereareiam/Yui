package me.whereareiam.yui.common.journey.engine;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.journey.JourneyCancelledEvent;
import me.whereareiam.yui.api.event.journey.JourneyCompletedEvent;
import me.whereareiam.yui.api.event.journey.JourneyEvent;
import me.whereareiam.yui.api.event.journey.JourneyFailedEvent;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.model.journey.definition.JourneyDefinition;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.type.journey.JourneyStatus;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Ends a journey: keeps the ended session, tells the steps it entered, publishes how it ended and removes it.
 */
@RequiredArgsConstructor
final class JourneyEnding {
	private final @NotNull JourneySessionService sessionService;
	private final @NotNull ApplicationEventPublisher eventPublisher;
	private final @NotNull StepHooks hooks = new StepHooks();

	<S> @NotNull Turn<S> complete(@NotNull JourneySession<S> session, @NotNull JourneyDefinition<Object> definition) {
		JourneySession<S> ended = session.ended(JourneyStatus.COMPLETED);
		sessionService.save(ended);
		hooks.completed(ended, definition);

		return publishAndRemove(ended, new JourneyCompletedEvent(ended));
	}

	<S> @NotNull Turn<S> cancel(@NotNull JourneySession<S> session, @NotNull JourneyDefinition<Object> definition) {
		JourneySession<S> ended = session.ended(JourneyStatus.CANCELLED);
		sessionService.save(ended);
		hooks.cancelled(ended, definition);

		return publishAndRemove(ended, new JourneyCancelledEvent(ended));
	}

	<S> @NotNull Turn<S> fail(@NotNull JourneySession<S> session, @NotNull JourneyDefinition<Object> definition) {
		JourneySession<S> ended = session.ended(JourneyStatus.FAILED);
		sessionService.save(ended);
		hooks.cancelled(ended, definition);

		return publishAndRemove(ended, new JourneyFailedEvent(ended));
	}

	private <S> @NotNull Turn<S> publishAndRemove(@NotNull JourneySession<S> ended, @NotNull JourneyEvent event) {
		eventPublisher.publishEvent(event);
		sessionService.delete(ended);

		return new Turn.Stop<>(ended);
	}
}
