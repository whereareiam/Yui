package me.whereareiam.yui.adapter.database.adapter.fluctlight;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.entity.fluctlight.LanguageEntity;
import me.whereareiam.yui.adapter.database.repository.fluctlight.LanguageRepository;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Keeps the languages Yui offers in {@code yui_languages}, one row per locale. A user's languages refer to these rows,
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
	@Transactional
	public void removeLanguage(DiscordLocale locale) {
		languageRepository.deleteByLocale(locale);
	}

	@Override
	public boolean languageExists(DiscordLocale locale) {
		return languageRepository.findByLocale(locale).isPresent();
	}

	@Override
	public List<DiscordLocale> getAvailableLanguages() {
		return languageRepository.findAll()
				.stream()
				.map(LanguageEntity::getLocale)
				.toList();
	}
}
