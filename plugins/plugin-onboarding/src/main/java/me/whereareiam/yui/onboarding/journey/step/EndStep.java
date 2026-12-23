package me.whereareiam.yui.onboarding.journey.step;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.OnboardingState;
import me.whereareiam.yui.onboarding.service.OnboardingEmbeds;
import me.whereareiam.yui.onboarding.service.VerifiedMembers;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * The last step: the member is verified and reads the end text, which may point to the rules. A verified member asked
 * some steps again stays verified and reads the same text.
 */
@Component
@RequiredArgsConstructor
@JourneyStep(journeyId = OnboardingJourneys.ID, stepId = EndStep.ID, order = 999)
public class EndStep implements JourneyStepDefinition<OnboardingState> {
	/**
	 * The step's id.
	 */
	public static final String ID = "end";

	private final VerifiedMembers verified;
	private final OnboardingEmbeds embeds;

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<OnboardingState> context) {
		OnboardingState state = context.state();
		if (!state.isAsking()) verified.verify(state.getMember());

		Message message = state.getMessage();
		if (message == null) state.getConversation().getChannel().sendMessageEmbeds(embeds.end(state.getMember())).queue();
		else message.editMessageEmbeds(embeds.end(state.getMember())).setComponents().queue(state::setMessage, error -> {
		});

		return JourneyInstruction.complete();
	}
}
