package me.whereareiam.yui.api.journey.definition;

import me.whereareiam.yui.api.model.journey.JourneyPolicyDecision;
import me.whereareiam.yui.api.model.journey.JourneyStepContext;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Optional journey-level configuration contract.
 */
public interface JourneyConfigurationDefinition {
	/**
	 * Provides preferred session store id for this journey.
	 *
	 * @return store id or {@code null} to use default resolution
	 */
	default @Nullable String sessionStore() {
		return null;
	}

	/**
	 * Asked before every step of the journey, before the step's group and the step itself: a journey may skip or
	 * redirect any step, its own or one a plugin added, such as onboarding that asks a verified member only some steps
	 * again.
	 *
	 * <pre>{@code
	 * public JourneyPolicyDecision evaluatePolicy(String stepId, JourneyStepContext<Object> context) {
	 *     MyState state = (MyState) context.state();
	 *     return state.asks(stepId) ? JourneyPolicyDecision.allow() : JourneyPolicyDecision.skip();
	 * }
	 * }</pre>
	 *
	 * @param stepId  the step about to be entered
	 * @param context the session
	 * @return the decision; the default lets the step and its group decide
	 */
	default @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull String stepId, @NotNull JourneyStepContext<Object> context) {
		return JourneyPolicyDecision.allow();
	}

	/**
	 * Rebuilds a journey that ran when Yui stopped. Yui keeps only where a journey stands ({@link JourneyPosition}); once
	 * every plugin is attached it asks the journey's configuration for the request that starts it again, and enters the
	 * journey at the step it stood on, keeping when it began and when the member last answered. The state is rebuilt from
	 * what the plugin keeps itself, such as the member's conversation, which the plugin took up with
	 * {@link me.whereareiam.yui.api.conversation.ConversationService#resume} as it started.
	 *
	 * <pre>{@code
	 * public CompletableFuture<Optional<JourneySessionRequest<?>>> resume(JourneyPosition position) {
	 *     return resumed.thenApply(taken -> conversations.find(position.getParticipantId(), ID))
	 *             .thenApply(found -> found.map(conversation -> JourneySessionRequest
	 *                     .builder(ID, position.getParticipantId(), MyState.class, new MyState(conversation))
	 *                     .build()));
	 * }
	 * }</pre>
	 *
	 * @param position where the journey stood
	 * @return the request that starts it again, or empty to let it end without a trace; the default ends it
	 */
	default @NotNull CompletableFuture<Optional<JourneySessionRequest<?>>> resume(@NotNull JourneyPosition position) {
		return CompletableFuture.completedFuture(Optional.empty());
	}
}
