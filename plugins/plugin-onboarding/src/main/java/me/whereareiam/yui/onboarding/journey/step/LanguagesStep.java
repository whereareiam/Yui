package me.whereareiam.yui.onboarding.journey.step;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.onboarding.journey.Choice;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.OnboardingState;
import me.whereareiam.yui.onboarding.service.OnboardingEmbeds;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The step {@code languages}: the member adds the other languages they speak, one click each, and goes on. Skipped when the
 * server offers no language they do not speak yet.
 */
@Component
@RequiredArgsConstructor
@JourneyStep(journeyId = OnboardingJourneys.ID, stepId = LanguagesStep.ID)
public class LanguagesStep implements JourneyStepDefinition<OnboardingState> {
	/**
	 * The step's id, which {@code settings.yml} lists it by.
	 */
	public static final String ID = "languages";

	private final FluctlightService fluctlights;
	private final LanguagePicker picker;
	private final LanguageButtons buttons;
	private final OnboardingEmbeds embeds;

	@Override
	public @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull JourneyStepContext<OnboardingState> context) {
		return isOpen(context.state().getMember()) ? JourneyPolicyDecision.allow() : JourneyPolicyDecision.skip();
	}

	@Override
	public @NotNull JourneyInstruction onEnter(@NotNull JourneyStepContext<OnboardingState> context) {
		Fluctlight member = fluctlights.get(context.state().getMember()).orElse(null);
		if (member == null) return JourneyInstruction.fail();

		show(context, member);

		return JourneyInstruction.waitForSignal();
	}

	@Override
	public @NotNull JourneyInstruction onSignal(@NotNull JourneyStepContext<OnboardingState> context, @NotNull JourneySignal signal) {
		Choice choice = Choice.of(signal).orElse(null);
		if (choice == Choice.CONTINUE) return JourneyInstruction.next();
		if (choice != Choice.LANGUAGE) return JourneyInstruction.waitForSignal();

		String locale = signal.attribute(Choice.LOCALE).orElse(null);
		Fluctlight member = fluctlights.get(context.state().getMember()).orElse(null);
		if (locale == null || member == null) return JourneyInstruction.waitForSignal();

		show(context, fluctlights.addAdditionalLanguage(member, DiscordLocale.from(locale)));

		return JourneyInstruction.waitForSignal();
	}

	/**
	 * @param member a member's user id
	 * @return whether the server offers a language they do not speak yet
	 */
	public boolean isOpen(long member) {
		return fluctlights.get(member).map(this::choices).filter(choices -> !choices.isEmpty()).isPresent();
	}

	private void show(JourneyStepContext<OnboardingState> context, Fluctlight member) {
		OnboardingState state = context.state();
		var rows = buttons.rows(choices(member), member, true, context.getSession().getId());
		Message message = state.getMessage();
		if (message == null) {
			state.getConversation().getChannel().sendMessageEmbeds(embeds.languages(member)).setComponents(rows).queue(state::setMessage);
			return;
		}

		message.editMessageEmbeds(embeds.languages(member)).setComponents(rows).queue(state::setMessage, error -> {
		});
	}

	private List<DiscordLocale> choices(Fluctlight member) {
		return picker.offered(language -> !member.speaks(language));
	}
}
