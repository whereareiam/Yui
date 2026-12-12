package me.whereareiam.yui.api.service;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The users Yui knows, kept in memory: a test puts the ones it needs, and each change keeps the new snapshot as
 * {@link FluctlightService} promises. A cleared user speaks the default language again, and no other.
 */
public final class InMemoryFluctlightService implements FluctlightService {
	private final Map<Long, Fluctlight> known = new HashMap<>();
	private final DiscordLocale defaultLanguage;

	/**
	 * @param defaultLanguage the language of a new user, as Yui's settings give it
	 */
	public InMemoryFluctlightService(@NotNull DiscordLocale defaultLanguage) {
		this.defaultLanguage = defaultLanguage;
	}

	/**
	 * Makes Yui know a user.
	 */
	public void put(@NotNull Fluctlight fluctlight) {
		known.put(fluctlight.getId(), fluctlight);
	}

	@Override
	public @NotNull Optional<Fluctlight> get(long userId) {
		return Optional.ofNullable(known.get(userId));
	}

	@Override
	public @NotNull Fluctlight get(@NotNull User user) {
		return known.computeIfAbsent(user.getIdLong(), _ -> Fluctlight.builder().user(user).primaryLanguage(defaultLanguage).build());
	}

	@Override
	public @NotNull Fluctlight changePrimaryLanguage(@NotNull Fluctlight fluctlight, @NotNull DiscordLocale language) {
		Set<DiscordLocale> additional = without(fluctlight.getAdditionalLanguages(), language);

		return kept(fluctlight.toBuilder().primaryLanguage(language).additionalLanguages(additional).build());
	}

	@Override
	public @NotNull Fluctlight addAdditionalLanguage(@NotNull Fluctlight fluctlight, @NotNull DiscordLocale language) {
		if (language == fluctlight.getPrimaryLanguage()) return kept(fluctlight);

		Set<DiscordLocale> additional = EnumSet.of(language);
		additional.addAll(fluctlight.getAdditionalLanguages());

		return kept(fluctlight.toBuilder().additionalLanguages(additional).build());
	}

	@Override
	public @NotNull Fluctlight removeAdditionalLanguage(@NotNull Fluctlight fluctlight, @NotNull DiscordLocale language) {
		return kept(fluctlight.toBuilder().additionalLanguages(without(fluctlight.getAdditionalLanguages(), language)).build());
	}

	@Override
	public @NotNull Fluctlight clear(@NotNull Fluctlight fluctlight) {
		return kept(Fluctlight.builder().user(fluctlight.getUser()).primaryLanguage(defaultLanguage).build());
	}

	private Fluctlight kept(Fluctlight fluctlight) {
		put(fluctlight);

		return fluctlight;
	}

	private static Set<DiscordLocale> without(Set<DiscordLocale> languages, DiscordLocale language) {
		return languages.stream().filter(held -> held != language).collect(Collectors.toSet());
	}
}
