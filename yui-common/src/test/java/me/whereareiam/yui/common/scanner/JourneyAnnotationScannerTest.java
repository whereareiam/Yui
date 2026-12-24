package me.whereareiam.yui.common.scanner;

import me.whereareiam.yui.api.annotation.journey.JourneyConfiguration;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.journey.session.model.JourneyPosition;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.api.journey.type.JourneyPolicyDecisionType;
import me.whereareiam.yui.common.journey.JourneyDefinitionRegistry;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class JourneyAnnotationScannerTest {
	@Test
	void aJourneysConfiguration_IsAskedItself_AndKeepsTheStoreItsAnnotationNames() {
		JourneyDefinitionRegistry registry = new JourneyDefinitionRegistry();
		try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Tour.class, TourStep.class)) {
			new JourneyAnnotationScanner(context, registry).scan(context);
		}

		JourneyConfigurationDefinition configuration = registry.get("tour").orElseThrow().getConfiguration();
		JourneyPosition position = new JourneyPosition("tour", 1L, "first", Instant.EPOCH, Instant.EPOCH);

		assertEquals("named", configuration.sessionStore());
		assertEquals(JourneyPolicyDecisionType.SKIP, configuration.evaluatePolicy("first", mock()).join().getType());
		assertTrue(configuration.resume(position).join().isPresent());
	}

	@JourneyConfiguration(journeyId = "tour", sessionStore = "named")
	static class Tour implements JourneyConfigurationDefinition {
		@Override
		public String sessionStore() {
			return "own";
		}

		@Override
		public @NotNull CompletableFuture<JourneyPolicyDecision> evaluatePolicy(
				@NotNull String stepId,
				@NotNull JourneyStepContext<Object> context
		) {
			return CompletableFuture.completedFuture(JourneyPolicyDecision.skip());
		}

		@Override
		public @NotNull CompletableFuture<Optional<JourneySessionRequest<?>>> resume(@NotNull JourneyPosition position) {
			return CompletableFuture.completedFuture(Optional.of(
					JourneySessionRequest.builder("tour", position.getParticipantId(), Object.class, new Object()).build()));
		}
	}

	@JourneyStep(journeyId = "tour", stepId = "first")
	static class TourStep implements JourneyStepDefinition<Object> {
		@Override
		public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<Object> context) {
			return JourneyInstruction.waitForSignal();
		}
	}
}
