package me.whereareiam.yui.interests.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.model.journey.JourneyInstruction;
import me.whereareiam.yui.api.model.journey.JourneyPolicyDecision;
import me.whereareiam.yui.api.model.journey.JourneySignal;
import me.whereareiam.yui.api.model.journey.JourneyStepContext;
import me.whereareiam.yui.api.type.journey.JourneySignalType;
import me.whereareiam.yui.interests.model.Groups;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * A step of onboarding, after the languages: a page for each group shown to the member, in order, with Back and Next
 * between them; Next on the last goes on. Skipped while {@code groups/} has none; a member to whom none is shown goes
 * on at once.
 */
@Component
@RequiredArgsConstructor
@JourneyStep(journeyId = InterestsStep.JOURNEY, stepId = InterestsStep.ID, order = 30)
public class InterestsStep implements JourneyStepDefinition<Object> {
	/**
	 * Onboarding's journey, which the step joins.
	 */
	public static final String JOURNEY = "onboarding";

	/**
	 * The step's id, which Onboarding is asked for earlier members.
	 */
	public static final String ID = "interests";

	private final ObjectProvider<Groups> groups;
	private final OnboardingPages pages;
	private final JourneyService journeys;

	@Override
	public @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull JourneyStepContext<Object> context) {
		return groups.getObject().all().isEmpty() ? JourneyPolicyDecision.skip() : JourneyPolicyDecision.allow();
	}

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<Object> context) {
		long member = context.getSession().getParticipantId();
		String session = context.getSession().getId();
		pages.first(member, session).thenAccept(shown -> {
			if (!shown) done(member, session);
		});

		return JourneyInstruction.waitForSignal();
	}

	@Override
	public @NotNull JourneyInstruction onSignal(@NotNull JourneyStepContext<Object> context, @NotNull JourneySignal signal) {
		return signal.getType() == Signal.DONE ? JourneyInstruction.next() : JourneyInstruction.waitForSignal();
	}

	/**
	 * Ends the step for the member: Next on the last page, or no group shown to them.
	 */
	void done(long member, @NotNull String session) {
		journeys.signal(session, Object.class, JourneySignal.builder(Signal.DONE).actorId(member).build());
	}

	/**
	 * The signals the step hears: the member is done.
	 */
	enum Signal implements JourneySignalType {
		DONE
	}
}
