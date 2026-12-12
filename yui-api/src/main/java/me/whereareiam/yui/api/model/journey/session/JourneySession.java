package me.whereareiam.yui.api.model.journey.session;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.With;
import me.whereareiam.yui.api.type.journey.JourneyPolicyDecisionType;
import me.whereareiam.yui.api.type.journey.JourneyStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Immutable runtime session for one journey participant execution. A change, such as entering a step or finishing,
 * gives a new session; whoever keeps the session (the engine, a store) replaces the old value with the new one.
 *
 * @param <S> journey state type
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@SuppressWarnings("unused")
public final class JourneySession<S> {
	private final @NotNull String id;
	private final @NotNull String journeyId;

	private final long participantId;

	private final @NotNull Payload<S> payload;

	@With(AccessLevel.PRIVATE)
	private final @NotNull Lifecycle lifecycle;

	@With(AccessLevel.PRIVATE)
	private final @NotNull Runtime runtime;

	/**
	 * Starts a new running session for a request.
	 *
	 * @param id      unique session id
	 * @param request the request the session starts for: journey, participant, state and attributes
	 * @param storeId backing store identifier
	 * @param <S>     journey state type
	 * @return the running session, on no step yet
	 */
	public static <S> @NotNull JourneySession<S> start(
			@NotNull String id,
			@NotNull JourneySessionRequest<S> request,
			@NotNull String storeId
	) {
		Payload<S> payload = new Payload<>(request.getState(), request.getStateType(), request.getAttributes());

		return new JourneySession<>(
				id,
				request.getJourneyId(),
				request.getParticipantId(),
				payload,
				Lifecycle.started(),
				new Runtime(storeId, Map.of(), Set.of())
		);
	}

	/**
	 * @return typed state object
	 */
	public @NotNull S getState() {
		return payload.state;
	}

	/**
	 * Returns state cast to requested type.
	 *
	 * @param stateType requested state type
	 * @param <T>       state type
	 * @return typed state
	 */
	@SuppressWarnings("unchecked")
	public <T> @NotNull T getState(@NotNull Class<T> stateType) {
		if (!stateType.isAssignableFrom(payload.stateType))
			throw new IllegalStateException("Journey session state type mismatch: requested="
					+ stateType.getName() + ", actual=" + payload.stateType.getName());

		return (T) payload.state;
	}

	/**
	 * Gives the session as it is once it entered a step: running on it, with the step among those entered.
	 *
	 * @param stepId the step entered
	 * @return the session on the step
	 */
	public @NotNull JourneySession<S> entering(@NotNull String stepId) {
		return withLifecycle(lifecycle.moved(stepId, JourneyStatus.RUNNING)).withRuntime(runtime.entered(stepId));
	}

	/**
	 * Gives the session as it is while it waits for a signal on its current step.
	 *
	 * @return the waiting session
	 */
	public @NotNull JourneySession<S> waiting() {
		return withLifecycle(lifecycle.moved(lifecycle.currentStepId, JourneyStatus.WAITING));
	}

	/**
	 * Gives the session as it is once it ended: in the given status, on no step.
	 *
	 * @param status how it ended, such as {@link JourneyStatus#COMPLETED}
	 * @return the ended session
	 */
	public @NotNull JourneySession<S> ended(@NotNull JourneyStatus status) {
		return withLifecycle(lifecycle.moved(null, status));
	}

	/**
	 * Gives the session with a group's policy decision remembered, so the group is not asked again.
	 *
	 * @param groupId  the group decided on
	 * @param decision what the group decided
	 * @return the session remembering the decision
	 */
	public @NotNull JourneySession<S> deciding(@NotNull String groupId, @NotNull JourneyPolicyDecisionType decision) {
		return withRuntime(runtime.decided(groupId, decision));
	}

	/**
	 * Session payload data.
	 *
	 * @param <S> journey state type
	 */
	@Getter
	public static final class Payload<S> {
		private final @NotNull S state;
		private final @NotNull Class<S> stateType;
		private final @NotNull JourneyAttributes attributes;

		private Payload(
				@NotNull S state,
				@NotNull Class<S> stateType,
				@Nullable JourneyAttributes attributes
		) {
			this.state = state;
			this.stateType = stateType;
			this.attributes = attributes == null ? JourneyAttributes.empty() : attributes;
		}
	}

	/**
	 * Session lifecycle values.
	 */
	@Getter
	@AllArgsConstructor(access = AccessLevel.PRIVATE)
	public static final class Lifecycle {
		private final @Nullable String currentStepId;
		private final @NotNull JourneyStatus status;
		private final @NotNull Instant startedAt;
		private final @NotNull Instant updatedAt;

		private static @NotNull Lifecycle started() {
			Instant now = Instant.now();

			return new Lifecycle(null, JourneyStatus.RUNNING, now, now);
		}

		private @NotNull Lifecycle moved(@Nullable String stepId, @NotNull JourneyStatus status) {
			return new Lifecycle(stepId, status, startedAt, Instant.now());
		}
	}

	/**
	 * Runtime-only engine data.
	 */
	@Getter
	public static final class Runtime {
		private final @NotNull String storeId;
		private final @NotNull Map<String, JourneyPolicyDecisionType> groupDecisions;
		private final @NotNull Set<String> enteredSteps;

		private Runtime(
				@NotNull String storeId,
				@NotNull Map<String, JourneyPolicyDecisionType> groupDecisions,
				@NotNull Set<String> enteredSteps
		) {
			this.storeId = storeId;
			this.groupDecisions = Map.copyOf(groupDecisions);
			this.enteredSteps = Set.copyOf(enteredSteps);
		}

		private @NotNull Runtime entered(@NotNull String stepId) {
			Set<String> steps = new HashSet<>(enteredSteps);
			steps.add(stepId);

			return new Runtime(storeId, groupDecisions, steps);
		}

		private @NotNull Runtime decided(@NotNull String groupId, @NotNull JourneyPolicyDecisionType decision) {
			Map<String, JourneyPolicyDecisionType> decisions = new HashMap<>(groupDecisions);
			decisions.put(groupId, decision);

			return new Runtime(storeId, decisions, enteredSteps);
		}
	}
}
