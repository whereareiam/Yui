package me.whereareiam.yui.common.journey.engine;

import me.whereareiam.yui.api.event.journey.JourneyCancelledEvent;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.model.journey.JourneyInstruction;
import me.whereareiam.yui.api.model.journey.JourneyStepContext;
import me.whereareiam.yui.api.model.journey.definition.JourneyDefinition;
import me.whereareiam.yui.api.model.journey.definition.descriptor.JourneyStepDescriptor;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import me.whereareiam.yui.api.type.journey.JourneyStatus;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class JourneyEngineTest {
	@Mock
	private JourneySessionService sessionService;
	@Mock
	private ApplicationEventPublisher events;

	@Test
	void cancelPublishesTerminalEvent() {
		JourneyEngine engine = new JourneyEngine(sessionService, events);

		AtomicBoolean cancelledHook = new AtomicBoolean(false);
		JourneyStepDefinition<Object> stepDefinition = new JourneyStepDefinition<>() {
			@Override
			public @NonNull JourneyInstruction onEnter(@NonNull JourneyStepContext<Object> context) {
				return JourneyInstruction.waitForSignal();
			}

			@Override
			public void onJourneyCancelled(@NonNull JourneyStepContext<Object> context) {
				cancelledHook.set(true);
			}
		};
		JourneyStepDescriptor<Object> step = new JourneyStepDescriptor<>("welcome", stepDefinition, "", 1);
		JourneyDefinition<Object> definition = new JourneyDefinition<>(
				"onboarding",
				List.of(step),
				List.of(),
				new JourneyConfigurationDefinition() {
				}
		);
		JourneySessionRequest<Object> request = JourneySessionRequest.builder("onboarding", 1L, Object.class, new Object()).build();
		JourneySession<Object> session = JourneySession.start("s1", request, "in-memory").entering("welcome");

		JourneySession<Object> cancelled = engine.cancel(session, definition);

		assertEquals(JourneyStatus.CANCELLED, cancelled.getLifecycle().getStatus());
		assertTrue(cancelledHook.get(), "timeout should trigger cancellation hooks");
		verify(sessionService).save(cancelled);
		verify(sessionService).delete(cancelled);
		verify(events).publishEvent(any(JourneyCancelledEvent.class));
	}
}
