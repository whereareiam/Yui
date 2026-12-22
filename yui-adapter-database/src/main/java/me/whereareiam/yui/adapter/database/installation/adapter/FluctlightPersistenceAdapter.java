package me.whereareiam.yui.adapter.database.installation.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.installation.entity.FluctlightEntity;
import me.whereareiam.yui.adapter.database.installation.entity.LanguageEntity;
import me.whereareiam.yui.adapter.database.installation.repository.FluctlightRepository;
import me.whereareiam.yui.adapter.database.installation.repository.LanguageRepository;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.api.persistence.core.fluctlight.FluctlightPersistence;
import me.whereareiam.yui.installation.api.Installation;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Stores the facts about users in {@code yui_fluctlights} and {@code yui_fluctlights_languages}. Joins the caller's
 * transaction, or opens one of its own.
 */
@Service
@Transactional(Installation.TRANSACTIONS)
@RequiredArgsConstructor
public class FluctlightPersistenceAdapter implements FluctlightPersistence {
	private final @NotNull FluctlightRepository fluctlightRepository;
	private final @NotNull LanguageRepository languageRepository;

	@Override
	public @NotNull Optional<Facts> load(long userId) {
		return fluctlightRepository.findById(userId).map(FluctlightPersistenceAdapter::facts);
	}

	@Override
	public void save(long userId, @NotNull Facts facts) {
		FluctlightEntity entity = fluctlightRepository.findById(userId)
				.orElseGet(() -> new FluctlightEntity(userId));

		entity.setPrimaryLanguage(facts.getPrimaryLanguage() == null ? null : language(facts.getPrimaryLanguage()));
		entity.setAdditionalLanguages(facts.getAdditionalLanguages().stream()
				.map(this::language)
				.collect(Collectors.toCollection(HashSet::new)));

		fluctlightRepository.save(entity);
	}

	private LanguageEntity language(DiscordLocale locale) {
		return languageRepository.findByLocale(locale)
				.orElseThrow(() -> new IllegalArgumentException("Yui offers no language " + locale));
	}

	private static Facts facts(FluctlightEntity entity) {
		DiscordLocale primary = entity.getPrimaryLanguage() == null ? null : entity.getPrimaryLanguage().getLocale();
		Set<DiscordLocale> additional = entity.getAdditionalLanguages() == null
				? Set.of()
				: entity.getAdditionalLanguages().stream().map(LanguageEntity::getLocale).collect(Collectors.toSet());

		return new Facts(primary, additional);
	}
}
