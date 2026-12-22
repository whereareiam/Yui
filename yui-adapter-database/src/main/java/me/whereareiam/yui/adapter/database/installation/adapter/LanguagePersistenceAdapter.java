package me.whereareiam.yui.adapter.database.installation.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.installation.entity.LanguageEntity;
import me.whereareiam.yui.adapter.database.installation.repository.LanguageRepository;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

/**
 * Keeps the languages Yui's servers offer in {@code yui_languages}, one row per locale. A user's languages refer to these rows,
 * so {@link FluctlightPersistenceAdapter} can store only a language that is offered here.
 */
@Service
@RequiredArgsConstructor
public class LanguagePersistenceAdapter implements LanguagePersistence {
	private final @NotNull LanguageRepository languageRepository;

	@Override
	public void addLanguage(DiscordLocale locale) {
		if (!languageExists(locale))
			languageRepository.save(new LanguageEntity(locale));
	}

	@Override
	public boolean languageExists(DiscordLocale locale) {
		return languageRepository.findByLocale(locale).isPresent();
	}
}
