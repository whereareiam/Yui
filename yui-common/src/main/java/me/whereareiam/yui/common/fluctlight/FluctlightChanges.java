package me.whereareiam.yui.common.fluctlight;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.Cancellable;
import me.whereareiam.yui.api.event.fluctlight.FluctlightClearEvent;
import me.whereareiam.yui.api.event.fluctlight.FluctlightClearedEvent;
import me.whereareiam.yui.api.event.fluctlight.FluctlightCreatedEvent;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.persistence.core.fluctlight.FluctlightPersistence;
import me.whereareiam.yui.api.persistence.core.fluctlight.FluctlightPersistence.Facts;
import me.whereareiam.yui.installation.api.Installation;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Loads and changes users, each in one transaction: load the stored facts, change them, save them.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class FluctlightChanges {
	// A person who never chose a language.
	private static final Facts UNKNOWN = new Facts(null, Set.of());

	private final @NotNull FluctlightPersistence persistence;
	private final @NotNull FluctlightCache cache;
	private final @NotNull ApplicationEventPublisher events;
	private final @NotNull ObjectProvider<Settings> settings;

	/**
	 * Loads a user, storing them when Yui has never seen them, their language still open.
	 */
	@Transactional(Installation.TRANSACTIONS)
	public @NotNull Fluctlight load(@NotNull User user) {
		Optional<Facts> stored = persistence.load(user.getIdLong());
		if (stored.isPresent()) return snapshot(user, stored.get());

		persistence.save(user.getIdLong(), UNKNOWN);
		Fluctlight created = snapshot(user, UNKNOWN);
		events.publishEvent(new FluctlightCreatedEvent(created));
		log.debug("Stored new user {}", created.getId());

		return created;
	}

	/**
	 * Applies a change to the user's stored facts. The before event is published first and may veto; the after event
	 * reaches transactional listeners once the change is committed, after the cache let the user go, so what they read
	 * is the change.
	 *
	 * @param given  the user the caller holds; only their identity is used, the facts are loaded again
	 * @param change what to change, from the user as this server sees them and what is stored about them
	 * @param before the cancellable event, made from the user before the change
	 * @param after  the event made from the user before and after the change
	 * @return the user after the change, or the current one when vetoed or unchanged
	 */
	@Transactional(Installation.TRANSACTIONS)
	public <B extends Cancellable, A> @NotNull Fluctlight change(
			@NotNull Fluctlight given,
			@NotNull BiFunction<Fluctlight, Facts, Facts> change,
			@NotNull Function<Fluctlight, B> before,
			@NotNull BiFunction<Fluctlight, Fluctlight, A> after
	) {
		User user = given.getUser();
		Facts stored = persistence.load(user.getIdLong()).orElse(UNKNOWN);
		Fluctlight current = snapshot(user, stored);
		Facts wanted = change.apply(current, stored);
		if (wanted.equals(stored) || vetoed(before.apply(current), current)) return current;

		persistence.save(user.getIdLong(), wanted);
		cache.invalidateAfterCommit(user.getIdLong());
		Fluctlight changed = snapshot(user, wanted);
		events.publishEvent(after.apply(current, changed));

		return changed;
	}

	/**
	 * Has the server forget a user: every part of Yui and each plugin forgets what it keeps, once the event reaches it.
	 * The languages stay, as they are the person's in every server.
	 *
	 * @param given the user
	 * @return the user, as Yui knows them still
	 */
	@Transactional(Installation.TRANSACTIONS)
	public @NotNull Fluctlight clear(@NotNull Fluctlight given) {
		User user = given.getUser();
		Fluctlight current = snapshot(user, persistence.load(user.getIdLong()).orElse(UNKNOWN));
		if (vetoed(new FluctlightClearEvent(current), current)) return current;

		cache.invalidateAfterCommit(user.getIdLong());
		events.publishEvent(new FluctlightClearedEvent(current));

		return current;
	}

	private boolean vetoed(Cancellable before, Fluctlight current) {
		events.publishEvent(before);
		if (before.isCancelled()) log.debug("A listener vetoed a change of user {}", current.getId());

		return before.isCancelled();
	}

	// Until a person chooses a language, the default one of whichever server they are met in takes its place.
	private Fluctlight snapshot(User user, Facts facts) {
		DiscordLocale primary = facts.getPrimaryLanguage() != null ? facts.getPrimaryLanguage() : settings.getObject().getLocale();

		return Fluctlight.builder()
				.user(user)
				.primaryLanguage(primary)
				.languageChosen(facts.getPrimaryLanguage() != null)
				.additionalLanguages(facts.getAdditionalLanguages())
				.build();
	}
}
