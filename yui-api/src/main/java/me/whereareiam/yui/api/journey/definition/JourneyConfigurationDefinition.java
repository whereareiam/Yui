package me.whereareiam.yui.api.journey.definition;

import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.journey.session.model.JourneyPosition;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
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
	 * Places a step among the journey's others, its own or one a plugin added, such as in the order a server's settings
	 * list them. Steps of a {@link me.whereareiam.yui.api.annotation.journey.JourneyGroup} are placed inside their group.
	 * It is asked each time the journey goes on, so a changed order holds at once.
	 *
	 * <pre>{@code
	 * public int order(String stepId, int order) {
	 *     return settings.getSteps().contains(stepId) ? settings.getSteps().indexOf(stepId) : order;
	 * }
	 * }</pre>
	 *
	 * @param stepId the step
	 * @param order  the order the step was registered with
	 * @return its place, lowest first; the default keeps the order it was registered with
	 */
	default int order(@NotNull String stepId, int order) {
		return order;
	}

	/**
	 * Asked before every step of the journey, before the step's group and the step itself: a journey may skip or
	 * redirect any step, its own or one a plugin added, such as onboarding that asks a verified member only some steps
	 * again. The journey stays where it is until the decision is known, so it may follow from conditions; a signal the
	 * member sends meanwhile is still heard by the step they are on, and the decision counts only if it moved nothing.
	 *
	 * <pre>{@code
	 * public CompletableFuture<JourneyPolicyDecision> evaluatePolicy(String stepId, JourneyStepContext<Object> context) {
	 *     return checks.check(place, context.getSession().getParticipantId())
	 *             .thenApply(verdict -> verdict.passed() ? JourneyPolicyDecision.allow() : JourneyPolicyDecision.skip());
	 * }
	 * }</pre>
	 *
	 * @param stepId  the step about to be entered
	 * @param context the session
	 * @return the decision; a failure ends the journey as failed, and the default lets the step and its group decide
	 */
	default @NotNull CompletableFuture<JourneyPolicyDecision> evaluatePolicy(
			@NotNull String stepId,
			@NotNull JourneyStepContext<Object> context
	) {
		return CompletableFuture.completedFuture(JourneyPolicyDecision.allow());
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
