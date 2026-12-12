package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.message.GeneratedJourneyMessages;
import me.whereareiam.yui.interests.message.JourneyMessages;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * What the topics step of onboarding shows a member: what it asks, the topics as a menu with their picks, and a
 * button to go on.
 */
@Component
@RequiredArgsConstructor
public class TopicScreen {
	private static final Words WORDS = new GeneratedWords();
	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();

	private final InteractionService interactions;
	private final TopicPicks picks;
	private final TopicMenu menu;
	private final TextService texts;
	private final Embeds embeds;

	/**
	 * @param member the member, in whose language it is written
	 * @return what the step asks
	 */
	public @NotNull MessageEmbed embed(@NotNull Fluctlight member) {
		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.topics().title(), member))
				.setDescription(texts.resolve(MESSAGES.topics().description(), member))
				.build();
	}

	/**
	 * @param member     the member, in whose language it is written and whose picks it shows
	 * @param attributes what the menu and the button carry to their handlers
	 * @param done       the path of the button that goes on
	 * @return the menu of topics, and below it the button
	 */
	public @NotNull List<ActionRow> rows(@NotNull Fluctlight member, @NotNull ComponentAttributes attributes, @NotNull String done) {
		String label = texts.resolve(WORDS.proceed(), member);
		Button proceed = interactions.createButton(ButtonStyle.SUCCESS, done, label, attributes);

		return List.of(ActionRow.of(menu.menu(member, picks.of(member.getId()), attributes)), ActionRow.of(proceed));
	}
}
