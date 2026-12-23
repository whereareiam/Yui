package me.whereareiam.yui.onboarding.journey.step;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.OnboardingState;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import me.whereareiam.yui.onboarding.service.VerifiedMembers;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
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

	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();

	private final VerifiedMembers verified;
	private final TextService texts;
	private final Embeds embeds;

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<OnboardingState> context) {
		OnboardingState state = context.state();
		if (!state.isAsking()) verified.verify(state.getMember());

		Message message = state.getMessage();
		if (message == null) state.getConversation().getChannel().sendMessageEmbeds(embed(state.getMember())).queue();
		else message.editMessageEmbeds(embed(state.getMember())).setComponents().queue(state::setMessage, error -> {
		});

		return JourneyInstruction.complete();
	}

	private MessageEmbed embed(long member) {
		return embeds.success()
				.setTitle(texts.resolve(MESSAGES.end().title(), member))
				.setDescription(texts.resolve(MESSAGES.end().description("<@" + member + ">"), member))
				.build();
	}
}
