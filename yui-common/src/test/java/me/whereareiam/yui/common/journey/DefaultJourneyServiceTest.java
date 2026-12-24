package me.whereareiam.yui.common.journey;

import me.whereareiam.yui.api.deadline.InMemoryDeadlines;
import me.whereareiam.yui.api.event.journey.JourneyCompletedEvent;
import me.whereareiam.yui.api.event.journey.JourneyFailedEvent;
import me.whereareiam.yui.api.event.journey.session.JourneySessionStartedEvent;
import me.whereareiam.yui.api.event.journey.step.JourneyStepCompletedEvent;
import me.whereareiam.yui.api.event.journey.step.JourneyStepEnteredEvent;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyStepDescriptor;
import me.whereareiam.yui.api.journey.definition.group.JourneyGroupDefinition;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.journey.session.model.JourneyPosition;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.api.journey.session.store.JourneySessionStore;
import me.whereareiam.yui.api.journey.type.JourneySignalType;
import me.whereareiam.yui.common.journey.engine.JourneyEngine;
import me.whereareiam.yui.common.journey.position.JourneyPositions;
import me.whereareiam.yui.common.journey.session.DefaultJourneySessionService;
import me.whereareiam.yui.common.journey.session.JourneyStoreRouting;
import me.whereareiam.yui.common.journey.session.store.DefaultJourneySessionStoreRegistry;
import me.whereareiam.yui.common.journey.session.store.InMemoryJourneySessionStore;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.env.Environment;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultJourneyServiceTest {
	private JourneyDefinitionRegistry definitions;
	@Mock
	private ApplicationEventPublisher events;
	@Mock
	private ObjectProvider<JourneySessionStore> storeProvider;
	@Mock
	private Environment environment;
	private static final Instant BEGAN = Instant.parse("2026-12-12T12:00:00Z");

	private DefaultJourneyService service;
	private JourneyPositions positions;

	@BeforeEach
	void setUp() {
		definitions = new JourneyDefinitionRegistry();
		when(storeProvider.orderedStream()).thenReturn(Stream.of(new InMemoryJourneySessionStore()));
		DefaultJourneySessionStoreRegistry stores = new DefaultJourneySessionStoreRegistry(storeProvider);
		JourneyStoreRouting storeRouting = new JourneyStoreRouting(environment);
		DefaultJourneySessionService sessionService = new DefaultJourneySessionService(
				stores,
				storeRouting,
				events
		);
		JourneyEngine engine = new JourneyEngine(
				sessionService,
				events
		);

		Clock clock = Clock.fixed(BEGAN, ZoneOffset.UTC);
		positions = new JourneyPositions(mock(), clock);
		JourneyTimeouts timeouts = new JourneyTimeouts(sessionService, definitions, engine, positions, new InMemoryDeadlines(), events,
				clock);
		service = new DefaultJourneyService(
				definitions,
				sessionService,
				engine,
				positions,
				timeouts
		);
	}

	@Test
	void aResumedJourneyEntersTheStepItStoodOn() {
		waitingSteps();

		JourneySession<Object> session = service.start(JourneySessionRequest.builder("onboarding", 5L, Object.class, new Object())
				.build()
				.resumedFrom(new JourneyPosition("onboarding", 5L, "languages", BEGAN, BEGAN)));

		assertEquals("languages", session.getLifecycle().getCurrentStepId());
	}

	@Test
	void aResumedJourneyWhoseStepIsGoneStartsFromItsBeginning() {
		waitingSteps();

		JourneySession<Object> session = service.start(JourneySessionRequest.builder("onboarding", 6L, Object.class, new Object())
				.build()
				.resumedFrom(new JourneyPosition("onboarding", 6L, "gone", BEGAN, BEGAN)));

		assertEquals("welcome", session.getLifecycle().getCurrentStepId());
	}

	@Test
	void aJourney_StaysWhereItIs_UntilItsConfigurationDecided() {
		CompletableFuture<JourneyPolicyDecision> decision = new CompletableFuture<>();
		advancingSteps(decision);

		String session = begin();
		service.signal(session, Object.class, JourneySignal.of(TestSignal.GO));
		assertEquals("welcome", step(session));

		decision.complete(JourneyPolicyDecision.allow());

		assertEquals("languages", step(session));
	}

	@Test
	void aDecision_IsTakenOnce_WhenTheMemberWentOnTwice() {
		CompletableFuture<JourneyPolicyDecision> decision = new CompletableFuture<>();
		AtomicInteger entered = advancingSteps(decision);

		String session = begin();
		service.signal(session, Object.class, JourneySignal.of(TestSignal.GO));
		service.signal(session, Object.class, JourneySignal.of(TestSignal.GO));
		decision.complete(JourneyPolicyDecision.allow());

		assertEquals(1, entered.get());
	}

	@Test
	void aDecision_OfAJourneyThatEndedMeanwhile_ChangesNothing() {
		CompletableFuture<JourneyPolicyDecision> decision = new CompletableFuture<>();
		AtomicInteger entered = advancingSteps(decision);

		String session = begin();
		service.signal(session, Object.class, JourneySignal.of(TestSignal.GO));
		service.cancel(session);
		decision.complete(JourneyPolicyDecision.allow());

		assertEquals(0, entered.get());
	}

	@Test
	void aDecisionThatFails_FailsTheJourney() {
		CompletableFuture<JourneyPolicyDecision> decision = new CompletableFuture<>();
		advancingSteps(decision);

		String session = begin();
		service.signal(session, Object.class, JourneySignal.of(TestSignal.GO));
		decision.completeExceptionally(new IllegalStateException("Discord did not answer"));

		assertTrue(service.findSession(session, Object.class).isEmpty());
		verify(events).publishEvent(any(JourneyFailedEvent.class));
	}

	// Two steps, the second entered as the decision says; counts how often it is.
	private AtomicInteger advancingSteps(CompletableFuture<JourneyPolicyDecision> decision) {
		AtomicInteger entered = new AtomicInteger();
		ApplicationContext context = mock(ApplicationContext.class);
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>("welcome", new JourneyStepDefinition<>() {
			@Override
			public @NonNull JourneyInstruction onEnter(@NonNull JourneyStepContext<Object> context) {
				return JourneyInstruction.waitForSignal();
			}

			@Override
			public @NonNull JourneyInstruction onSignal(@NonNull JourneyStepContext<Object> context, @NonNull JourneySignal signal) {
				return JourneyInstruction.next();
			}
		}, "", 10));
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>("languages", _ -> {
			entered.incrementAndGet();
			return JourneyInstruction.waitForSignal();
		}, "", 20));
		definitions.registerConfiguration(context, "onboarding", new JourneyConfigurationDefinition() {
			@Override
			public @NonNull CompletableFuture<JourneyPolicyDecision> evaluatePolicy(
					@NonNull String stepId,
					@NonNull JourneyStepContext<Object> context
			) {
				return stepId.equals("languages") ? decision : CompletableFuture.completedFuture(JourneyPolicyDecision.allow());
			}
		});

		return entered;
	}

	private String begin() {
		return service.start(JourneySessionRequest.builder("onboarding", 7L, Object.class, new Object()).build()).getId();
	}

	private String step(String session) {
		return service.findSession(session, Object.class).orElseThrow().getLifecycle().getCurrentStepId();
	}

	private void waitingSteps() {
		ApplicationContext context = mock(ApplicationContext.class);
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>(
				"welcome", _ -> JourneyInstruction.waitForSignal(), "", 10
		));
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>(
				"languages", _ -> JourneyInstruction.waitForSignal(), "", 20
		));
	}

	@Test
	void groupSkipSkipsAllGroupStepsAndCompletes() {
		ApplicationContext context = mock(ApplicationContext.class);
		definitions.registerGroup(context, "onboarding", "optional", 100, new JourneyGroupDefinition<>() {
			@Override
			public @NonNull JourneyPolicyDecision evaluatePolicy(@NonNull JourneyStepContext<Object> context) {
				return JourneyPolicyDecision.skip();
			}
		});
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>(
				"welcome", _ -> JourneyInstruction.next(), "", 10
		));
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>(
				"optional-step", _ -> JourneyInstruction.fail(), "optional", 20
		));

		JourneySession<Object> session = service.start(JourneySessionRequest.builder("onboarding", 1L, Object.class, new Object()).build());

		assertTrue(service.findSession(session.getId(), Object.class).isEmpty());
		verify(events).publishEvent(any(JourneyCompletedEvent.class));
		verify(events, never()).publishEvent(any(JourneyFailedEvent.class));
	}

	@Test
	void stepGuardFailPublishesFailedAndCleansSession() {
		ApplicationContext context = mock(ApplicationContext.class);
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>("welcome", new JourneyStepDefinition<>() {
			@Override
			public @NonNull JourneyPolicyDecision evaluatePolicy(@NonNull JourneyStepContext<Object> context) {
				return JourneyPolicyDecision.reject();
			}

			@Override
			public @NonNull JourneyInstruction onEnter(@NonNull JourneyStepContext<Object> context) {
				return JourneyInstruction.waitForSignal();
			}
		}, "", 10));

		JourneySession<Object> session = service.start(JourneySessionRequest.builder("onboarding", 2L, Object.class, new Object()).build());

		assertTrue(service.findSession(session.getId(), Object.class).isEmpty());
		verify(events).publishEvent(any(JourneyFailedEvent.class));
	}

	@Test
	void publishesStepCompletedBeforeJourneyCompleted() {
		ApplicationContext context = mock(ApplicationContext.class);
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>(
				"welcome", _ -> JourneyInstruction.complete(), "", 10
		));

		service.start(JourneySessionRequest.builder("onboarding", 3L, Object.class, new Object()).build());

		var inOrder = inOrder(events);
		inOrder.verify(events).publishEvent(any(JourneySessionStartedEvent.class));
		inOrder.verify(events).publishEvent(any(JourneyStepEnteredEvent.class));
		inOrder.verify(events).publishEvent(any(JourneyStepCompletedEvent.class));
		inOrder.verify(events).publishEvent(any(JourneyCompletedEvent.class));
	}

	@Test
	void concurrentSignalsAreSerializedPerSession() throws Exception {
		AtomicInteger inFlight = new AtomicInteger();
		AtomicInteger maxInFlight = new AtomicInteger();
		CountDownLatch firstEntered = new CountDownLatch(1);
		AtomicBoolean secondSignalling = new AtomicBoolean();
		Queue<Throwable> failures = new ConcurrentLinkedQueue<>();
		Thread[] second = new Thread[1];
		BooleanSupplier secondQueued = () -> inFlight.get() > 1
				|| (secondSignalling.get() && second[0].getState() == Thread.State.WAITING);

		ApplicationContext context = mock(ApplicationContext.class);
		definitions.registerStep(context, "onboarding", new JourneyStepDescriptor<Object>("welcome", new JourneyStepDefinition<>() {
			@Override
			public @NonNull JourneyInstruction onEnter(@NonNull JourneyStepContext<Object> context) {
				return JourneyInstruction.waitForSignal();
			}

			@Override
			public @NonNull JourneyInstruction onSignal(@NonNull JourneyStepContext<Object> context, @NonNull JourneySignal signal) {
				int now = inFlight.incrementAndGet();
				maxInFlight.accumulateAndGet(now, Math::max);
				if (firstEntered.getCount() > 0) {
					firstEntered.countDown();
					awaitUpToDeadline(secondQueued);
				}

				inFlight.decrementAndGet();
				return JourneyInstruction.waitForSignal();
			}
		}, "", 10));

		JourneySession<Object> session = service.start(JourneySessionRequest.builder("onboarding", 4L, Object.class, new Object()).build());
		JourneySignal signal = JourneySignal.of(TestSignal.GO);

		Thread first = new Thread(() -> signal(session, signal, failures));
		second[0] = new Thread(() -> {
			try {
				firstEntered.await();
			} catch (InterruptedException interrupted) {
				failures.add(interrupted);
				return;
			}

			secondSignalling.set(true);
			signal(session, signal, failures);
		});

		first.start();
		second[0].start();
		first.join();
		second[0].join();

		assertTrue(failures.isEmpty(), "signal threads failed: " + failures);
		assertEquals(1, maxInFlight.get(), "signals should run one-at-a-time for same session");
	}

	private void signal(JourneySession<Object> session, JourneySignal signal, Queue<Throwable> failures) {
		try {
			service.signal(session.getId(), Object.class, signal);
		} catch (Throwable throwable) {
			failures.add(throwable);
		}
	}

	// The first signal holds the session until the second one queues for it, or would run beside it.
	private static void awaitUpToDeadline(BooleanSupplier condition) {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		while (!condition.getAsBoolean() && System.nanoTime() < deadline)
			Thread.onSpinWait();
	}

	private enum TestSignal implements JourneySignalType {
		GO
	}
}
