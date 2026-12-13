package me.whereareiam.yui.common.atlas.file;

import lombok.Value;
import me.whereareiam.yui.api.atlas.AtlasKind;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The files of {@code atlas/} as Yui read them: every name, the file it is written in, and its ids under each kind's
 * name as the file wrote it ({@code role} or {@code roles}).
 */
@Value
public class AtlasIndex {
	/**
	 * Every name, in alphabetical order.
	 */
	@NotNull Map<String, Entry> entries;

	/**
	 * @return the name's entry, empty when no file writes it
	 */
	public @NotNull Optional<Entry> get(@NotNull String name) {
		return Optional.ofNullable(entries.get(name));
	}

	/**
	 * One name of a file.
	 */
	@Value
	public static class Entry {
		/**
		 * The file it is written in, relative to {@code atlas/}.
		 */
		@NotNull String file;

		/**
		 * Its ids, under each kind's name as the file wrote it.
		 */
		@NotNull Map<String, Set<Long>> ids;

		/**
		 * @return its ids of the kind, written under the kind's singular or plural name
		 */
		public @NotNull Set<Long> ids(@NotNull AtlasKind kind) {
			Set<Long> found = new LinkedHashSet<>(ids.getOrDefault(kind.singular(), Set.of()));
			found.addAll(ids.getOrDefault(kind.plural(), Set.of()));

			return Collections.unmodifiableSet(found);
		}
	}
}
