package me.whereareiam.yui.common.language;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.PayloadButton;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Yui's {@link LanguagePicker}: the languages stored from {@code languages.yml}, each a button that shows what
 * {@link LanguageNames} shows for it and carries its locale as the payload.
 */
@Component
@RequiredArgsConstructor
public class DefaultLanguagePicker implements LanguagePicker {
	private final @NotNull InteractionService interactions;
	private final @NotNull LanguagePersistence stored;
	private final @NotNull LanguageNames names;

	@Override
	public @NotNull List<DiscordLocale> offered(@NotNull Predicate<DiscordLocale> filter) {
		return stored.getAvailableLanguages().stream().filter(Objects::nonNull).filter(filter).toList();
	}

	@Override
	public @NotNull List<Button> buttons(
			@NotNull String path,
			@NotNull List<DiscordLocale> languages,
			@NotNull Fluctlight reader,
			@NotNull ComponentAttributes attributes
	) {
		return languages.stream().map(language -> button(path, language, reader, attributes)).toList();
	}

	@Override
	public @NotNull Optional<DiscordLocale> picked(@NotNull GenericComponentInteractionCreateEvent event) {
		return Optional.ofNullable(interactions.getPayload(event))
				.map(DiscordLocale::from)
				.filter(language -> language != DiscordLocale.UNKNOWN);
	}

	private Button button(String path, DiscordLocale language, Fluctlight reader, ComponentAttributes attributes) {
		String locale = language.getLocale();
		PayloadButton button = names.emoji(language)
				.map(emoji -> interactions.createButton(ButtonStyle.SECONDARY, path, emoji, locale, attributes))
				.orElseGet(() -> interactions.createButton(ButtonStyle.SECONDARY, path, names.name(language, reader), locale, attributes));

		return button.getButton();
	}
}
