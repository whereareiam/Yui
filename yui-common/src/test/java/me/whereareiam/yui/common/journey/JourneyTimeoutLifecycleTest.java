package me.whereareiam.yui.common.journey;

import me.whereareiam.yui.api.event.journey.JourneyCancelledEvent;
import me.whereareiam.yui.api.event.journey.JourneyCompletedEvent;
import me.whereareiam.yui.api.event.journey.JourneyFailedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionRemovedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionStartedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionTimeoutEvent;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.model.journey.definition.JourneyDefinition;
import me.whereareiam.yui.api.model.journey.session.JourneyAttributes;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import me.whereareiam.yui.common.journey.JourneyDefinitionRegistry;
import me.whereareiam.yui.common.journey.engine.JourneyEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.TaskScheduler;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JourneyTimeoutLifecycleTest {
	private JourneyTimeoutLifecycle lifecycle;
	@Mock
	private JourneySessionService sessionService;
	@Mock
	private JourneyDefinitionRegistry definitionRegistry;
	@Mock
	private JourneyEngine engine;
	@Mock
	private ApplicationEventPublisher eventPublisher;
	@Mock
	private TaskScheduler taskScheduler;
	@Mock
	private ScheduledFuture<?> scheduled;

	@BeforeEach
	void setUp() {
		lifecycle = new JourneyTimeoutLifecycle(sessionService, definitionRegistry, engine, eventPublisher, taskScheduler);
	}

	@Test
	void schedulesTimeoutOnSessionStarted() {
		JourneySession<Object> session = sessionWithTimeout("s1");
		JourneyConfigurationDefinition configuration = new JourneyConfigurationDefinition() {
		};
		JourneyDefinition<Object> definition = new JourneyDefinition<>("onboarding", List.of(), List.of(), configuration);
		doReturn(scheduled).when(taskScheduler).schedule(any(Runnable.class), any(Instant.class));
		when(definitionRegistry.get("onboarding")).thenReturn(Optional.of(definition));
		when(sessionService.findAny("s1")).thenReturn(Optional.of(session));
		when(sessionService.withLock(eq("s1"), any(Supplier.class))).thenAnswer(invocation -> {
			Supplier<?> supplier = invocation.getArgument(1);
			return supplier.get();
		});
		when(engine.cancel(session, definition)).thenReturn(session);

		lifecycle.onSessionStarted(new JourneySessionStartedEvent(session));
		runTimeout();

		verify(engine).cancel(session, definition);
		verify(eventPublisher).publishEvent(any(JourneySessionTimeoutEvent.class));
	}

	@Test
	void doesNotScheduleWhenTimeoutMissing() {
		JourneySession<Object> session = JourneySession.start("s2", request(null), "in-memory");

		lifecycle.onSessionStarted(new JourneySessionStartedEvent(session));

		verify(taskScheduler, never()).schedule(any(Runnable.class), any(Instant.class));
	}

	@Test
	void cancelsOnTerminalAndRemovalEvents() {
		doReturn(scheduled).when(taskScheduler).schedule(any(Runnable.class), any(Instant.class));

		JourneySession<Object> completed = sessionWithTimeout("s3");
		lifecycle.onSessionStarted(new JourneySessionStartedEvent(completed));
		lifecycle.onSessionCompleted(new JourneyCompletedEvent(completed));

		JourneySession<Object> cancelled = sessionWithTimeout("s4");
		lifecycle.onSessionStarted(new JourneySessionStartedEvent(cancelled));
		lifecycle.onSessionCancelled(new JourneyCancelledEvent(cancelled));

		JourneySession<Object> failed = sessionWithTimeout("s5");
		lifecycle.onSessionStarted(new JourneySessionStartedEvent(failed));
		lifecycle.onSessionFailed(new JourneyFailedEvent(failed));

		JourneySession<Object> removed = sessionWithTimeout("s6");
		lifecycle.onSessionStarted(new JourneySessionStartedEvent(removed));
		lifecycle.onSessionRemoved(new JourneySessionRemovedEvent(removed));

		verify(scheduled, times(4)).cancel(false);
	}

	private void runTimeout() {
		ArgumentCaptor<Runnable> timeout = ArgumentCaptor.forClass(Runnable.class);
		verify(taskScheduler).schedule(timeout.capture(), any(Instant.class));
		timeout.getValue().run();
	}

	private static JourneySession<Object> sessionWithTimeout(String sessionId) {
		JourneyAttributes attributes = JourneyAttributes.builder()
				.put(JourneyKeys.TIMEOUT_SECONDS, 1L)
				.build();

		return JourneySession.start(sessionId, request(attributes), "in-memory");
	}

	private static JourneySessionRequest<Object> request(JourneyAttributes attributes) {
		return JourneySessionRequest.builder("onboarding", 1L, Object.class, new Object())
				.attributes(attributes)
				.build();
	}
}
