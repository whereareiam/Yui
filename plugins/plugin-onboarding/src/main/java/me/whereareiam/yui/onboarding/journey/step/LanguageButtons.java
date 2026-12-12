package me.whereareiam.yui.onboarding.journey.step;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.component.ButtonGrid;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.onboarding.journey.Choice;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The buttons of a language step's message: Yui's language picker with the languages the step offers, and optionally a
 * button to go on. Only the member onboarding may use them.
 */
@Component
@RequiredArgsConstructor
class LanguageButtons {
	private static final Words WORDS = new GeneratedWords();

	private final InteractionService interactions;
	private final LanguagePicker picker;
	private final TextService texts;

	/**
	 * @param choices the languages to offer
	 * @param member  the member onboarding, in whose language the buttons are
	 * @param proceed whether the member may go on
	 * @param session the member's journey
	 * @return the rows of buttons
	 */
	List<ActionRow> rows(List<DiscordLocale> choices, Fluctlight member, boolean proceed, String session) {
		ComponentAttributes attributes = JourneyKeys.forSession(session, member.getId());
		List<Button> buttons = new ArrayList<>(picker.buttons(Choice.LANGUAGE.getPath(), choices, member, attributes));
		if (proceed) {
			String label = texts.resolve(WORDS.proceed(), member);
			buttons.add(interactions.createButton(ButtonStyle.SUCCESS, Choice.CONTINUE.getPath(), label, attributes));
		}

		return ButtonGrid.rows(buttons);
	}
}
