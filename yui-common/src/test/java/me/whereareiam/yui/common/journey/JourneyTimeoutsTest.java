package me.whereareiam.yui.common.journey;

import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.InMemoryDeadlines;
import me.whereareiam.yui.api.event.journey.JourneyCancelledEvent;
import me.whereareiam.yui.api.event.journey.JourneyCompletedEvent;
import me.whereareiam.yui.api.event.journey.JourneyFailedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionRemovedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionStartedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionTimeoutEvent;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.journey.session.model.JourneyAttributes;
import me.whereareiam.yui.api.journey.session.model.JourneyPosition;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.common.journey.engine.JourneyEngine;
import me.whereareiam.yui.common.journey.position.JourneyPositions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JourneyTimeoutsTest {
	private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");
	private static final String KEY = "journey.timeout:onboarding:1";

	private final MutableClock clock = MutableClock.of(NOON, ZoneOffset.UTC);
	private final InMemoryDeadlines deadlines = new InMemoryDeadlines();
	private final JourneyPositions positions = new JourneyPositions(mock(), clock);
	@Mock
	private JourneySessionService sessionService;
	@Mock
	private JourneyDefinitionRegistry definitionRegistry;
	@Mock
	private JourneyEngine engine;
	@Mock
	private ApplicationEventPublisher eventPublisher;
	private JourneyTimeouts timeouts;

	@BeforeEach
	void setUp() {
		timeouts = new JourneyTimeouts(sessionService, definitionRegistry, engine, positions, deadlines, eventPublisher, clock);
	}

	@Test
	void onSessionStarted_AResumedJourney_CountsFromTheLastAnswerItKept() {
		JourneySessionRequest<Object> request = request(60L).resumedFrom(new JourneyPosition("onboarding", 1L, "welcome", NOON,
				NOON.minusSeconds(20)));
		positions.begin(request);

		timeouts.onSessionStarted(new JourneySessionStartedEvent(JourneySession.start("s1", request, "in-memory")));

		assertEquals(Optional.of(new Deadline(KEY, JourneyTimeouts.TIMEOUT, "s1", NOON.plusSeconds(40))), deadlines.find(KEY));
	}

	@Test
	void answered_TheTimeoutCountsFromNow() {
		JourneySession<Object> session = session("s1", 60L);
		timeouts.onSessionStarted(new JourneySessionStartedEvent(session));

		clock.add(Duration.ofSeconds(30));
		timeouts.answered(session);

		assertEquals(NOON.plusSeconds(90), deadlines.find(KEY).orElseThrow().getDueAt());
	}

	@Test
	void onSessionStarted_WithoutATimeout_SetsNothing() {
		timeouts.onSessionStarted(new JourneySessionStartedEvent(session("s1", null)));

		assertEquals(List.of(), deadlines.all());
	}

	@Test
	void anEnd_CallsTheTimeoutOff() {
		JourneySession<Object> session = session("s1", 60L);
		timeouts.onSessionStarted(new JourneySessionStartedEvent(session));
		timeouts.onSessionCompleted(new JourneyCompletedEvent(session));
		assertEquals(List.of(), deadlines.all());

		timeouts.onSessionStarted(new JourneySessionStartedEvent(session));
		timeouts.onSessionCancelled(new JourneyCancelledEvent(session));
		timeouts.onSessionStarted(new JourneySessionStartedEvent(session));
		timeouts.onSessionFailed(new JourneyFailedEvent(session));
		timeouts.onSessionStarted(new JourneySessionStartedEvent(session));
		timeouts.onSessionRemoved(new JourneySessionRemovedEvent(session));

		assertEquals(List.of(), deadlines.all());
	}

	@Test
	@SuppressWarnings("unchecked")
	void run_CancelsTheSessionAndPublishesItTimedOut() {
		JourneySession<Object> session = session("s1", 60L);
		JourneyDefinition<Object> definition = new JourneyDefinition<>("onboarding", List.of(), List.of(),
				new JourneyConfigurationDefinition() {
				});
		when(sessionService.withLock(eq("s1"), any(Supplier.class)))
				.thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(1)).get());
		when(sessionService.findAny("s1")).thenReturn(Optional.of(session));
		when(definitionRegistry.get("onboarding")).thenReturn(Optional.of(definition));
		when(engine.cancel(session, definition)).thenReturn(session);

		timeouts.run(new Deadline(KEY, JourneyTimeouts.TIMEOUT, "s1", NOON));

		verify(engine).cancel(session, definition);
		verify(eventPublisher).publishEvent(any(JourneySessionTimeoutEvent.class));
	}

	private static JourneySession<Object> session(String id, Long timeout) {
		return JourneySession.start(id, request(timeout), "in-memory");
	}

	private static JourneySessionRequest<Object> request(Long timeout) {
		JourneyAttributes attributes = timeout == null
				? null
				: JourneyAttributes.builder().put(JourneyKeys.TIMEOUT_SECONDS, timeout).build();

		return JourneySessionRequest.builder("onboarding", 1L, Object.class, new Object())
				.attributes(attributes)
				.build();
	}
}
