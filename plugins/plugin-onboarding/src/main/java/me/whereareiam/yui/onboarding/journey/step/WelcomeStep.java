package me.whereareiam.yui.onboarding.journey.step;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.journey.JourneyInstruction;
import me.whereareiam.yui.api.model.journey.JourneySignal;
import me.whereareiam.yui.api.model.journey.JourneyStepContext;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.onboarding.journey.Choice;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.OnboardingState;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The first step: the member picks their primary language. The continue button appears once they picked one, and at once
 * for a member who chose it before, such as in another server Yui is in.
 */
@Component
@RequiredArgsConstructor
@JourneyStep(journeyId = OnboardingJourneys.ID, stepId = WelcomeStep.ID, order = 10)
public class WelcomeStep implements JourneyStepDefinition<OnboardingState> {
	/**
	 * The step's id: a member who entered it was asked to onboard.
	 */
	public static final String ID = "welcome";

	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();

	private final FluctlightService fluctlights;
	private final LanguagePicker picker;
	private final LanguageButtons buttons;
	private final LanguageNames names;
	private final TextService texts;
	private final Embeds embeds;

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<OnboardingState> context) {
		OnboardingState state = context.state();
		Fluctlight member = fluctlights.get(state.getMember()).orElse(null);
		if (member == null) return JourneyInstruction.fail();

		Message description = member.isLanguageChosen() ? known(member) : MESSAGES.welcome().description(member.getAsMention());
		state.getConversation().getChannel()
				.sendMessageEmbeds(embed(member, description))
				.setComponents(rows(member, context))
				.queue(state::setMessage);

		return JourneyInstruction.waitForSignal();
	}

	@Override
	public @NotNull JourneyInstruction onSignal(@NotNull JourneyStepContext<OnboardingState> context, @NotNull JourneySignal signal) {
		Choice choice = Choice.of(signal).orElse(null);
		if (choice == Choice.CONTINUE) return JourneyInstruction.next();
		if (choice != Choice.LANGUAGE) return JourneyInstruction.waitForSignal();

		OnboardingState state = context.state();
		String locale = signal.attribute(Choice.LOCALE).orElse(null);
		Fluctlight member = fluctlights.get(state.getMember()).orElse(null);
		if (locale == null || member == null || state.getMessage() == null) return JourneyInstruction.waitForSignal();

		Fluctlight changed = fluctlights.changePrimaryLanguage(member, DiscordLocale.from(locale));
		state.getMessage().editMessageEmbeds(embed(changed, MESSAGES.welcome().description(changed.getAsMention())))
				.setComponents(rows(changed, context))
				.queue(state::setMessage, error -> {
				});

		return JourneyInstruction.waitForSignal();
	}

	// The languages to pick from: every one, or once the member chose theirs, the others and the button to go on.
	private List<ActionRow> rows(Fluctlight member, JourneyStepContext<OnboardingState> context) {
		boolean chosen = member.isLanguageChosen();
		List<DiscordLocale> choices = picker.offered(language -> !chosen || language != member.getPrimaryLanguage());

		return buttons.rows(choices, member, chosen, context.getSession().getId());
	}

	private Message known(Fluctlight member) {
		return MESSAGES.welcome().known(member.getAsMention(), names.name(member.getPrimaryLanguage(), member));
	}

	private MessageEmbed embed(Fluctlight member, Message description) {
		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.welcome().title(), member))
				.setDescription(texts.resolve(description, member))
				.build();
	}
}
