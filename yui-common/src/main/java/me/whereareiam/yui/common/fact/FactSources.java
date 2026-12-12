package me.whereareiam.yui.common.fact;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.FactSource;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/**
 * Every {@link FactSource}: Yui's own, found by type in its context, and each running plugin's, which
 * {@link FactSourcesPart} adds as it starts. A source may be a plugin's, so what it throws is logged here and the other
 * sources, and whoever asked, go on.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FactSources {
	private final @NotNull List<FactSource> yui;
	private final List<FactSource> plugins = new CopyOnWriteArrayList<>();

	/**
	 * @return every source, Yui's first
	 */
	public @NotNull List<FactSource> all() {
		return Stream.concat(yui.stream(), plugins.stream()).toList();
	}

	/**
	 * @param fact a fact, as its source names it
	 * @return its source
	 */
	public @NotNull Optional<FactSource> find(@NotNull String fact) {
		return all().stream().filter(source -> source.fact().equals(fact)).findFirst();
	}

	/**
	 * @param source a source
	 * @param member the member's user id
	 * @return the roles the source answers for the member, or none when it failed
	 */
	public @NotNull List<FactRole> roles(@NotNull FactSource source, long member) {
		try {
			return source.roles(member);
		} catch (RuntimeException failure) {
			log.error("[Roles] The source of {} could not answer the roles of {}", source.fact(), member, failure);
			return List.of();
		}
	}

	/**
	 * Has the source forget the member.
	 *
	 * @return whether it did
	 */
	public boolean forget(@NotNull FactSource source, long member) {
		try {
			source.forget(member);
			return true;
		} catch (RuntimeException failure) {
			log.error("[Roles] The source of {} could not forget {}", source.fact(), member, failure);
			return false;
		}
	}

	/**
	 * Adds a starting plugin's sources.
	 *
	 * @throws IllegalStateException when one names a fact another source has
	 */
	void add(@NotNull Collection<FactSource> sources) {
		for (FactSource source : sources)
			if (find(source.fact()).isPresent())
				throw new IllegalStateException("A source of the fact " + source.fact() + " exists already");

		plugins.addAll(sources);
	}

	/**
	 * Removes a stopping plugin's sources.
	 */
	void remove(@NotNull Collection<FactSource> sources) {
		plugins.removeAll(sources);
	}
}
