package me.whereareiam.yui.rooms.settings.page;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The page of Settings that picks the languages whose speakers may join, for a room limited to languages: any of the
 * languages the server offers ({@code languages.yml}).
 */
@Order(4)
@Component
@RequiredArgsConstructor
public class LanguagesPage implements DialogPage<SettingsDraft> {
	private static final SettingsMessages.LanguagesPage MESSAGES = new GeneratedSettingsMessages().languages();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull LanguageNames names;

	@Override
	public boolean applies(@NotNull SettingsDraft draft) {
		return draft.getSetup().getAdmission() == Admission.LANGUAGES;
	}

	@Override
	public @NotNull MessageEmbed show(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		boolean nothing = draft.getChoices().getLanguages().isEmpty();
		return embeds.primary()
				.setTitle(texts.resolve(MESSAGES.title(), user))
				.setDescription(texts.resolve(nothing ? MESSAGES.nothing() : MESSAGES.description(), user))
				.build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull SettingsDraft draft, @NotNull Fluctlight user) {
		Set<DiscordLocale> picked = draft.getSetup().getLanguages();
		return draft.getChoices().getLanguages().stream()
				.map(language -> SelectOption.of(names.name(language, user), language.getLocale())
						.withDefault(picked.contains(language)))
				.toList();
	}

	@Override
	public int most(@NotNull SettingsDraft draft) {
		return Math.max(1, draft.getChoices().getLanguages().size());
	}

	@Override
	public void chosen(@NotNull SettingsDraft draft, @NotNull List<String> values) {
		Set<DiscordLocale> languages = values.stream().map(DiscordLocale::from).collect(Collectors.toSet());
		draft.change(setup -> setup.clearLanguages().languages(languages));
	}

	@Override
	public boolean complete(@NotNull SettingsDraft draft) {
		return !draft.getSetup().getLanguages().isEmpty();
	}
}
