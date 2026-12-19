package me.whereareiam.yui.adapter.command.executor.language;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.component.ButtonGrid;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The two screens of {@code /language}: picking the primary language, then the additional ones. Each offers the
 * languages not chosen yet and the controls to go on; {@code LanguageCommand} listens to the buttons by the ids named
 * here and shows the screen again after each pick.
 */
@Component
@RequiredArgsConstructor
public class LanguageChoice {
	/**
	 * The listener of a primary language's button; the payload is the language's locale.
	 */
	public static final String SELECT_PRIMARY_LISTENER = "command_language_select_primary";

	/**
	 * The listener of an additional language's button; the payload is the language's locale.
	 */
	public static final String SELECT_ADDITIONAL_LISTENER = "command_language_select_additional";

	/**
	 * The listener that goes on from the primary language to the additional ones.
	 */
	public static final String CONTINUE_LISTENER = "command_language_continue";

	/**
	 * The listener that finishes the choice.
	 */
	public static final String CONFIRM_LISTENER = "command_language_confirm";

	/**
	 * The listener that leaves the choice.
	 */
	public static final String CANCEL_LISTENER = "command_language_cancel";

	private static final CommandMessages.Language MESSAGES = new GeneratedCommandMessages().language();
	private static final Words WORDS = new GeneratedWords();

	private final @NotNull LanguagePicker picker;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	/**
	 * Shows the languages the member may make their primary one, all but the current.
	 *
	 * @param event         where the member asked: the command is replied to, a button's message is edited
	 * @param fluctlight    the member
	 * @param postSelection whether the member picked one already, so they may go on or finish instead of leaving
	 */
	public void showPrimary(@NotNull IReplyCallback event, @NotNull Fluctlight fluctlight, boolean postSelection) {
		EmbedBuilder embed = embeds.primary()
				.setTitle(texts.resolve(MESSAGES.primary().title(), fluctlight))
				.setDescription(texts.resolve(MESSAGES.primary().description(), fluctlight));

		DiscordLocale primary = fluctlight.getPrimaryLanguage();
		List<Button> buttons = new ArrayList<>(languages(SELECT_PRIMARY_LISTENER, fluctlight, Set.of(primary)));
		if (postSelection) {
			buttons.add(interactions.createButton(ButtonStyle.SUCCESS, CONTINUE_LISTENER, texts.resolve(WORDS.proceed(), fluctlight)));
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, CONFIRM_LISTENER, texts.resolve(WORDS.confirm(), fluctlight)));
		} else {
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, CANCEL_LISTENER, texts.resolve(WORDS.cancel(), fluctlight)));
		}

		replyOrEdit(event, embed, ButtonGrid.rows(buttons));
	}

	/**
	 * Shows the languages the member may add, all but the primary and those added; once one is added, the member may
	 * finish, before that only leave.
	 *
	 * @param event      the button's interaction, whose message is edited
	 * @param fluctlight the member
	 */
	public void showAdditional(@NotNull IReplyCallback event, @NotNull Fluctlight fluctlight) {
		EmbedBuilder embed = embeds.primary()
				.setTitle(texts.resolve(MESSAGES.additional().title(), fluctlight))
				.setDescription(texts.resolve(MESSAGES.additional().description(), fluctlight));

		Set<DiscordLocale> added = fluctlight.getAdditionalLanguages();
		Set<DiscordLocale> excluded = new HashSet<>(added);
		excluded.add(fluctlight.getPrimaryLanguage());

		List<Button> buttons = new ArrayList<>(languages(SELECT_ADDITIONAL_LISTENER, fluctlight, excluded));
		if (added.isEmpty())
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, CANCEL_LISTENER, texts.resolve(WORDS.cancel(), fluctlight)));
		else
			buttons.add(interactions.createButton(ButtonStyle.SECONDARY, CONFIRM_LISTENER, texts.resolve(WORDS.confirm(), fluctlight)));

		replyOrEdit(event, embed, ButtonGrid.rows(buttons));
	}

	// The languages offered but the excluded ones, a button each.
	private List<Button> languages(String listener, Fluctlight fluctlight, Set<DiscordLocale> excluded) {
		List<DiscordLocale> offered = picker.offered(language -> !excluded.contains(language));

		return picker.buttons(listener, offered, fluctlight, ComponentAttributes.empty());
	}

	private static void replyOrEdit(IReplyCallback event, EmbedBuilder embed, List<ActionRow> rows) {
		if (event instanceof ButtonInteractionEvent bie) {
			bie.editMessageEmbeds(embed.build())
					.setComponents(rows)
					.queue();
			return;
		}

		event.replyEmbeds(embed.build())
				.setEphemeral(true)
				.setComponents(rows)
				.queue();
	}
}
