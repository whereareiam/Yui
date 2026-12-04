package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.fluctlight.FluctlightService;
import me.whereareiam.yui.api.message.GeneratedLanguageMessages;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.LanguageMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.PayloadButton;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import me.whereareiam.yui.api.persistence.LanguagePersistence;
import me.whereareiam.yui.api.util.Components;
import me.whereareiam.yui.api.util.style.StyleKit;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class LanguageCommand {
	private final FluctlightService fluctlightService;
	private final LanguagePersistence languagePersistence;
	private final ObjectProvider<Languages> languagesProvider;
	private final TextService texts;

	private static final String SELECT_PRIMARY_LISTENER = "command_language_select_primary";
	private static final String SELECT_ADDITIONAL_LISTENER = "command_language_select_additional";
	private static final String CONTINUE_LISTENER = "command_language_continue";
	private static final String CONFIRM_LISTENER = "command_language_confirm";
	private static final String CANCEL_LISTENER = "command_language_cancel";
	private static final CommandMessages.Language MESSAGES = new GeneratedCommandMessages().language();
	private static final LanguageMessages LANGUAGES = new GeneratedLanguageMessages();
	private static final Words WORDS = new GeneratedWords();

	@Definition("language")
	@Command("language")
	public void onCommand(Interaction interaction) {
		showPrimaryLanguageSelection(interaction.replyCallback(), interaction.fluctlight(), false);
	}

	@ComponentListener(SELECT_PRIMARY_LISTENER)
	public void onSelectPrimaryLanguage(Fluctlight fluctlight, ButtonInteractionEvent event) {
		String payload = Components.payload(event);
		if (payload == null || payload.isBlank()) {
			event.deferEdit().queue();
			return;
		}

		DiscordLocale selectedLanguage = DiscordLocale.from(payload);

		// Picking a primary language starts the choice over. The new primary leaves the additional languages with the
		// change itself, so its role is never taken away in between.
		Fluctlight changed = fluctlight;
		for (DiscordLocale language : fluctlight.getAdditionalLanguages())
			if (language != selectedLanguage)
				changed = fluctlightService.removeAdditionalLanguage(changed, language);

		changed = fluctlightService.changePrimaryLanguage(changed, selectedLanguage);

		showPrimaryLanguageSelection(event, changed, true);
	}

	@ComponentListener(CONTINUE_LISTENER)
	public void onContinue(Fluctlight fluctlight, ButtonInteractionEvent event) {
		showAdditionalLanguageSelection(event, fluctlight);
	}

	@ComponentListener(SELECT_ADDITIONAL_LISTENER)
	public void onSelectAdditionalLanguage(Fluctlight fluctlight, ButtonInteractionEvent event) {
		String payload = Components.payload(event);
		if (payload == null || payload.isBlank()) {
			event.deferEdit().queue();
			return;
		}

		DiscordLocale selectedLanguage = DiscordLocale.from(payload);
		Fluctlight changed = fluctlightService.addAdditionalLanguage(fluctlight, selectedLanguage);

		showAdditionalLanguageSelection(event, changed);
	}

	@ComponentListener(CONFIRM_LISTENER)
	public void onConfirm(Fluctlight fluctlight, ButtonInteractionEvent event) {
		EmbedBuilder embed = StyleKit.embeds().success().setTitle(texts.resolve(MESSAGES.success().title(), fluctlight));
		event.editMessageEmbeds(embed.build())
				.setComponents()
				.queue();
	}

	@ComponentListener(CANCEL_LISTENER)
	public void onCancel(Fluctlight fluctlight, ButtonInteractionEvent event) {
		event.editMessageEmbeds(StyleKit.embeds().info()
						.setTitle(texts.resolve(MESSAGES.cancelled().title(), fluctlight))
						.build())
				.setComponents()
				.queue();
	}

	private void showPrimaryLanguageSelection(IReplyCallback event, Fluctlight fluctlight, boolean postSelection) {
		EmbedBuilder embed = StyleKit.embeds().primary()
				.setTitle(texts.resolve(MESSAGES.primary().title(), fluctlight))
				.setDescription(texts.resolve(MESSAGES.primary().description(), fluctlight));

		// Exclude ONLY the current primary (ignore additional languages here)
		Set<DiscordLocale> excluded = new HashSet<>();
		excluded.add(fluctlight.getPrimaryLanguage());

		List<Button> languageButtons = buildLanguageButtons(
				languagePersistence.getAvailableLanguages(),
				excluded,
				SELECT_PRIMARY_LISTENER
		);

		// Footer controls:
		List<Button> footer = new ArrayList<>();
		if (postSelection) {
			footer.add(Components.button(
					ButtonStyle.SUCCESS,
					CONTINUE_LISTENER,
					texts.resolve(WORDS.proceed(), fluctlight)
			));
			footer.add(Components.button(
					ButtonStyle.SECONDARY,
					CONFIRM_LISTENER,
					texts.resolve(WORDS.confirm(), fluctlight)
			));
		} else {
			footer.add(Components.button(
					ButtonStyle.SECONDARY,
					CANCEL_LISTENER,
					texts.resolve(WORDS.cancel(), fluctlight)
			));
		}

		List<ActionRow> rows = toActionRows(languageButtons, footer);

		replyOrEdit(event, embed, rows);
	}

	private void showAdditionalLanguageSelection(IReplyCallback event, Fluctlight fluctlight) {
		EmbedBuilder embed = StyleKit.embeds().primary()
				.setTitle(texts.resolve(MESSAGES.additional().title(), fluctlight))
				.setDescription(texts.resolve(MESSAGES.additional().description(), fluctlight));

		Set<DiscordLocale> currentAdditionals = fluctlight.getAdditionalLanguages();

		// Exclude primary + already-selected additionals
		Set<DiscordLocale> excluded = new HashSet<>(currentAdditionals);
		excluded.add(fluctlight.getPrimaryLanguage());

		List<Button> languageButtons = buildLanguageButtons(
				languagePersistence.getAvailableLanguages(),
				excluded,
				SELECT_ADDITIONAL_LISTENER
		);

		// Footer controls: show Confirm if we have any additionals, otherwise Cancel
		List<Button> footer = new ArrayList<>();
		if (!currentAdditionals.isEmpty()) {
			footer.add(Components.button(
					ButtonStyle.SECONDARY,
					CONFIRM_LISTENER,
					texts.resolve(WORDS.confirm(), fluctlight)
			));
		} else {
			footer.add(Components.button(
					ButtonStyle.SECONDARY,
					CANCEL_LISTENER,
					texts.resolve(WORDS.cancel(), fluctlight)
			));
		}

		List<ActionRow> rows = toActionRows(languageButtons, footer);

		replyOrEdit(event, embed, rows);
	}

	private List<Button> buildLanguageButtons(Collection<DiscordLocale> all, Set<DiscordLocale> excluded, String listenerId) {
		if (all == null || all.isEmpty()) return Collections.emptyList();

		Languages languages = languagesProvider.getObject();

		return all.stream()
				.filter(Objects::nonNull)
				.filter(lang -> excluded == null || !excluded.contains(lang))
				.map(lang -> buildLanguageButton(lang, listenerId, languages))
				.map(PayloadButton::getButton)
				.toList();
	}

	private PayloadButton buildLanguageButton(DiscordLocale lang, String listenerId, Languages languages) {
		String emoji = languages.get(lang).map(Language::getEmoji).orElse(null);
		String displayName = name(lang);

		if (emoji != null && !emoji.isBlank()) {
			try {
				return Components.button(
						ButtonStyle.SECONDARY,
						listenerId,
						Emoji.fromFormatted(emoji),
						lang.getLocale()
				);
			} catch (IllegalArgumentException ignored) {
				// Fall back to label when emoji is invalid.
			}
		}

		String label = (displayName != null && !displayName.isBlank()) ? displayName : fallbackLabel(lang);
		return Components.button(
				ButtonStyle.SECONDARY,
				listenerId,
				label,
				lang.getLocale()
		);
	}

	private String fallbackLabel(DiscordLocale locale) {
		String nativeName = locale.getNativeName();
		if (!nativeName.isBlank())
			return nativeName;

		return locale.getLocale();
	}

	private List<ActionRow> toActionRows(List<Button> mainButtons, List<Button> footerButtons) {
		List<ActionRow> rows = new ArrayList<>();
		List<Button> working = new ArrayList<>(mainButtons == null ? List.of() : mainButtons);

		final int perRow = 5;

		for (int i = 0; i < working.size(); i += perRow) {
			int end = Math.min(i + perRow, working.size());
			rows.add(ActionRow.of(working.subList(i, end)));
		}

		if (footerButtons != null && !footerButtons.isEmpty()) {
			if (!rows.isEmpty()) {
				// Try to place footer into last row if there is capacity
				List<Button> lastRowButtons = rows.getLast().getButtons();
				int lastRowSize = lastRowButtons.size();
				int remaining = perRow - lastRowSize;

				if (remaining > 0) {
					List<Button> toPlace = footerButtons.subList(0, Math.min(remaining, footerButtons.size()));
					List<Button> combined = new ArrayList<>(lastRowButtons);
					combined.addAll(toPlace);
					rows.set(rows.size() - 1, ActionRow.of(combined));
					footerButtons = footerButtons.subList(toPlace.size(), footerButtons.size());
				}
			}

			for (int i = 0; i < footerButtons.size(); i += perRow) {
				int end = Math.min(i + perRow, footerButtons.size());
				rows.add(ActionRow.of(footerButtons.subList(i, end)));
			}
		}

		return rows;
	}

	private void replyOrEdit(IReplyCallback event, EmbedBuilder embed, List<ActionRow> rows) {
		List<ActionRow> components = (rows == null) ? List.of() : rows;

		if (event instanceof ButtonInteractionEvent bie) {
			bie.editMessageEmbeds(embed.build())
					.setComponents(components)
					.queue();
			return;
		}

		if (event instanceof SlashCommandInteractionEvent sce) {
			sce.replyEmbeds(embed.build())
					.setEphemeral(true)
					.setComponents(components)
					.queue();
			return;
		}

		event.replyEmbeds(embed.build())
				.setEphemeral(true)
				.setComponents(components)
				.queue();
	}

	// A language's name is a text of messages/<locale>/languages.yml, in Yui's default locale; without one, Discord's own.
	// The language's name in Yui's default locale, from languages.yml's texts; Discord's own name without one.
	private String name(DiscordLocale language) {
		Message name = LANGUAGES.language(language.getLocale()).name();

		return texts.has(name) ? texts.resolve(name) : language.getNativeName();
	}
}
