package me.whereareiam.yui.adapter.command.executor.language;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.GeneratedLanguageMessages;
import me.whereareiam.yui.api.message.LanguageMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.PayloadButton;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A button per language a member may pick, showing the language's emoji from {@code languages.yml}, or its name
 * without one, and carrying the language's locale as its payload.
 */
@Component
@RequiredArgsConstructor
class LanguageButtons {
	private static final LanguageMessages LANGUAGES = new GeneratedLanguageMessages();

	private final @NotNull ObjectProvider<Languages> languagesProvider;
	private final @NotNull TextService texts;
	private final @NotNull InteractionService interactions;

	/**
	 * @param all        the languages Yui speaks, if it knows them
	 * @param excluded   those not offered
	 * @param listenerId the listener the buttons call
	 * @return a button for each language offered
	 */
	@NotNull List<Button> of(@Nullable Collection<DiscordLocale> all, @NotNull Set<DiscordLocale> excluded, @NotNull String listenerId) {
		if (all == null || all.isEmpty()) return Collections.emptyList();

		Languages languages = languagesProvider.getObject();

		return all.stream()
				.filter(Objects::nonNull)
				.filter(lang -> !excluded.contains(lang))
				.map(lang -> button(lang, listenerId, languages))
				.map(PayloadButton::getButton)
				.toList();
	}

	private PayloadButton button(DiscordLocale lang, String listenerId, Languages languages) {
		String emoji = languages.get(lang).map(Language::getEmoji).orElse(null);
		String displayName = name(lang);

		if (emoji != null && !emoji.isBlank()) {
			try {
				return interactions.createButton(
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

		return interactions.createButton(
				ButtonStyle.SECONDARY,
				listenerId,
				label,
				lang.getLocale()
		);
	}

	private static String fallbackLabel(DiscordLocale locale) {
		String nativeName = locale.getNativeName();
		if (!nativeName.isBlank()) return nativeName;

		return locale.getLocale();
	}

	// The language's name in Yui's default locale, from languages.yml's texts; Discord's own name without one.
	private String name(DiscordLocale language) {
		Message name = LANGUAGES.language(language.getLocale()).name();

		return texts.has(name) ? texts.resolve(name) : language.getNativeName();
	}
}
