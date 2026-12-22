package me.whereareiam.yui.api.persistence.core.fluctlight;

import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

/**
 * Keeps the languages Yui's servers offer in the database, so the languages a person speaks can refer to them. Each
 * server adds those of its {@code languages.yml} when it starts and on {@code /reload}; which of them it offers is
 * {@link me.whereareiam.yui.api.language.LanguagePicker}'s.
 */
public interface LanguagePersistence {
	void addLanguage(@NotNull DiscordLocale locale);

	boolean languageExists(@NotNull DiscordLocale locale);
}
