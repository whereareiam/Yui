package me.whereareiam.yui.common.journey.engine;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.journey.step.JourneyStepEnteredEvent;
import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyGroupDescriptor;
import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyStepDescriptor;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.type.JourneyPolicyDecisionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Enters a step: asks the journey, its group and then the step itself whether the member takes it, follows a skip or a redirect
 * to the step it leads to, and on the step taken runs its entry code.
 */
@RequiredArgsConstructor
final class StepEntry {
	private final @NotNull JourneySessionService sessionService;
	private final @NotNull ApplicationEventPublisher eventPublisher;
	private final @NotNull JourneyEnding ending;

	<S> @NotNull Turn<S> enter(
			@NotNull JourneySession<S> session,
			@NotNull JourneyDefinition<Object> definition,
			@NotNull String stepId,
			int depth
	) {
		if (depth > JourneyEngine.MAX_TRANSITION_DEPTH) return ending.fail(session, definition);

		return new Turn.Deciding<>(session, stepId,
				definition.getConfiguration().evaluatePolicy(stepId, StepContexts.of(session, null)), depth);
	}

	/**
	 * Goes on once the journey's configuration decided on the step: asks the step's group and the step itself, and enters
	 * it when both let it.
	 */
	<S> @NotNull Turn<S> decided(
			@NotNull Turn.Deciding<S> asked,
			@NotNull JourneyPolicyDecision journey,
			@NotNull JourneyDefinition<Object> definition
	) {
		JourneySession<S> session = asked.getSession();
		String stepId = asked.getStepId();
		int depth = asked.getDepth();
		JourneyStepDescriptor<Object> step = definition.findStep(stepId)
				.orElseThrow(() -> new IllegalStateException("Unknown step id: " + stepId));

		Turn<S> diverted = divert(session, definition, stepId, journey, depth);
		if (diverted != null) return diverted;

		Decided<S> group = decideGroup(session, definition, step.getGroupId());
		diverted = divert(group.session(), definition, stepId, group.decision(), depth);
		if (diverted != null) return diverted;

		JourneyPolicyDecision policy = step.getDefinition().evaluatePolicy(StepContexts.of(group.session(), null));
		diverted = divert(group.session(), definition, stepId, policy, depth);
		if (diverted != null) return diverted;

		JourneySession<S> entered = group.session().entering(stepId);
		sessionService.save(entered);
		eventPublisher.publishEvent(new JourneyStepEnteredEvent(entered, stepId));

		JourneyInstruction instruction = step.getDefinition().onEnter(StepContexts.of(entered, null));

		return new Turn.Next<>(entered, stepId, instruction, depth);
	}

	boolean isNotValidStep(@NotNull JourneyDefinition<Object> definition, @Nullable String stepId) {
		return stepId == null || stepId.isBlank() || definition.findStep(stepId).isEmpty();
	}

	private <S> @Nullable Turn<S> divert(
			@NotNull JourneySession<S> session,
			@NotNull JourneyDefinition<Object> definition,
			@NotNull String stepId,
			@NotNull JourneyPolicyDecision decision,
			int depth
	) {
		return switch (decision.getType()) {
			case ALLOW -> null;
			case SKIP -> {
				String next = definition.nextStepIdAfter(stepId);
				yield next == null ? ending.complete(session, definition) : enter(session, definition, next, depth + 1);
			}
			case REDIRECT -> {
				String redirect = decision.getStepId();
				if (redirect == null || isNotValidStep(definition, redirect)) yield ending.fail(session, definition);

				yield enter(session, definition, redirect, depth + 1);
			}
			case REJECT -> ending.fail(session, definition);
		};
	}

	private <S> @NotNull Decided<S> decideGroup(
			@NotNull JourneySession<S> session,
			@NotNull JourneyDefinition<Object> definition,
			@Nullable String groupId
	) {
		if (groupId == null || groupId.isBlank()) return new Decided<>(session, JourneyPolicyDecision.allow());

		JourneyPolicyDecisionType cached = session.getRuntime().getGroupDecisions().get(groupId);
		if (cached == JourneyPolicyDecisionType.ALLOW) return new Decided<>(session, JourneyPolicyDecision.allow());
		if (cached == JourneyPolicyDecisionType.SKIP) return new Decided<>(session, JourneyPolicyDecision.skip());

		JourneyGroupDescriptor<Object> group = definition.findGroup(groupId)
				.orElseThrow(() -> new IllegalStateException("Unknown group id: " + groupId));
		JourneyPolicyDecision decision = group.getDefinition().evaluatePolicy(StepContexts.of(session, null));
		JourneyPolicyDecisionType type = decision.getType();
		if (type != JourneyPolicyDecisionType.ALLOW && type != JourneyPolicyDecisionType.SKIP) return new Decided<>(session, decision);

		return new Decided<>(session.deciding(groupId, type), decision);
	}

	private record Decided<S>(@NotNull JourneySession<S> session, @NotNull JourneyPolicyDecision decision) {
	}
}
