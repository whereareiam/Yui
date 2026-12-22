package me.whereareiam.yui.adapter.database.installation.repository;

import me.whereareiam.yui.adapter.database.installation.entity.LanguageEntity;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Reads and writes the rows of {@code yui_languages}, the languages Yui offers, found by their locale.
 */
@Repository
public interface LanguageRepository extends JpaRepository<LanguageEntity, Integer> {
	void deleteByLocale(@NotNull DiscordLocale locale);

	@NotNull Optional<LanguageEntity> findByLocale(@NotNull DiscordLocale locale);
}
