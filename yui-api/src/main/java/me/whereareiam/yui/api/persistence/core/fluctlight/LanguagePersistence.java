package me.whereareiam.yui.api.persistence.core.fluctlight;

import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Keeps the languages Yui offers in the database, so a member's languages can refer to them. Yui brings the stored
 * languages in line with {@code languages.yml} when it starts and on {@code /reload}; the onboarding offers what is
 * stored.
 */
public interface LanguagePersistence {
	void addLanguage(@NotNull DiscordLocale locale);

	void removeLanguage(@NotNull DiscordLocale locale);

	boolean languageExists(@NotNull DiscordLocale locale);

	@NotNull List<DiscordLocale> getAvailableLanguages();
}
