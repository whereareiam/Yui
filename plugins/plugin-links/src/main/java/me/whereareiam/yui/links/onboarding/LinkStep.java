package me.whereareiam.yui.links.onboarding;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.links.api.model.LinkTarget;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The step {@code links} of onboarding: the member links their accounts, one target after the other, or goes on
 * with Not now where the accounts are not required. It moves on by itself once the source says the account is linked, and
 * is skipped for a member who has nothing left to link. While nobody can tell whether they are linked the step is shown
 * all the same, since the source says who is linked once it knows.
 */
@Component
@RequiredArgsConstructor
@WithPlugin("onboarding")
@JourneyStep(journeyId = LinkStep.JOURNEY, stepId = LinkStep.ID)
public class LinkStep implements JourneyStepDefinition<Object> {
	/**
	 * Onboarding's journey, which the step joins.
	 */
	public static final String JOURNEY = "onboarding";

	/**
	 * The step's id, which Onboarding's settings list it by.
	 */
	public static final String ID = "links";

	private final @NotNull AskedTargets targets;
	private final @NotNull LinkStepLook look;
	private final @NotNull LinkStepAnswers answers;
	private final @NotNull OnboardingService onboarding;

	@Override
	public @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull JourneyStepContext<Object> context) {
		boolean linked = targets.open(context.getSession().getParticipantId()).isEmpty();

		return linked ? JourneyPolicyDecision.skip() : JourneyPolicyDecision.allow();
	}

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<Object> context) {
		return show(context, targets.open(context.getSession().getParticipantId()));
	}

	@Override
	public @NotNull JourneyInstruction onSignal(@NotNull JourneyStepContext<Object> context, @NotNull JourneySignal signal) {
		long member = context.getSession().getParticipantId();
		LinkTarget done = signal.attribute(LinkStepAnswers.TARGET).orElse(null);
		// A second click, or a link of a target the member is past, moves nothing.
		if (done == null || !answers.isAwaited(member, done)) return JourneyInstruction.waitForSignal();

		// Not now of a message shown before the accounts were required: the member is asked again, without it.
		boolean refused = signal.getType() == LinkStepAnswers.Signal.LATER && targets.isRequired();

		return show(context, refused ? targets.open(member) : targets.openAfter(member, done));
	}

	@Override
	public void onJourneyCompleted(@NotNull JourneyStepContext<Object> context) {
		answers.forget(context.getSession().getParticipantId());
	}

	@Override
	public void onJourneyCancelled(@NotNull JourneyStepContext<Object> context) {
		answers.forget(context.getSession().getParticipantId());
	}

	// Shows the first of the targets, or goes on when there is none.
	private JourneyInstruction show(JourneyStepContext<Object> context, List<LinkTarget> open) {
		long member = context.getSession().getParticipantId();
		if (open.isEmpty()) {
			answers.forget(member);
			return JourneyInstruction.next();
		}

		LinkTarget target = open.getFirst();
		String session = context.getSession().getId();
		onboarding.show(member, look.step(target, targets.all().size() > 1, session, member));
		answers.await(member, session, target);

		return JourneyInstruction.waitForSignal();
	}
}
