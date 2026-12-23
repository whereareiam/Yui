package me.whereareiam.yui.common.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import me.whereareiam.yui.common.language.config.LanguagesProvider;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The languages this server offers its members: those of {@code languages.yml} and the default locale. At startup and
 * on every reload it adds them to the stored languages, which a person's own refer to; other servers may offer more,
 * so it takes none away. A database that fails is logged, and Yui goes on with the languages stored before.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LanguageService implements Reloadable {
	private final @NotNull LanguagesProvider languagesProvider;
	private final @NotNull LanguagePersistence languagePersistence;
	private final @NotNull ObjectProvider<Settings> settings;

	/**
	 * @return the languages offered here, in the order of the file; the default locale is always one, listed or not
	 */
	public @NotNull Set<DiscordLocale> offered() {
		Set<DiscordLocale> offered = new LinkedHashSet<>(languagesProvider.get().all().keySet());
		DiscordLocale defaultLocale = settings.getObject().getLocale();
		if (defaultLocale != DiscordLocale.UNKNOWN) offered.add(defaultLocale);

		return offered;
	}

	@PostConstruct
	@Override
	public void reload() {
		try {
			offered().stream().filter(locale -> !languagePersistence.languageExists(locale)).forEach(locale -> {
				languagePersistence.addLanguage(locale);
				log.info("[LanguageService] Added language {} to database", locale);
			});
		} catch (DataAccessException e) {
			log.error("[LanguageService] Error storing the languages", e);
		}
	}
}
