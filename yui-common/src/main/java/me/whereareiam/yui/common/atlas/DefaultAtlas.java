package me.whereareiam.yui.common.atlas;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.exception.AtlasException;
import me.whereareiam.yui.common.atlas.file.AtlasIndex;
import me.whereareiam.yui.common.atlas.file.AtlasProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Atlas over its sources, such as the channels of {@code channels/}, and the files of {@code atlas/} as last read: a
 * source's name comes first; a file's ids of a kind are those under the kind's singular and plural names.
 */
@Service
@RequiredArgsConstructor
public class DefaultAtlas implements Atlas {
	private final @NotNull AtlasProvider files;
	private final @NotNull AtlasKinds kinds;
	private final @NotNull List<AtlasSource> sources;

	@Override
	public @NotNull Set<Long> ids(@NotNull AtlasRef ref) {
		return ids(ref.kind(), ref.getText());
	}

	@Override
	public long id(@NotNull AtlasRef ref) {
		Set<Long> ids = ids(ref);
		if (ids.size() != 1)
			throw new AtlasException("atlas: " + ref + " stands for " + ids.size() + " " + ref.kind().plural() + " where one "
					+ ref.kind().singular() + " goes");

		return ids.iterator().next();
	}

	@Override
	public @NotNull Set<Long> ids(@NotNull AtlasKind kind, @NotNull String text) {
		String name = text.trim();
		if (!name.isEmpty() && name.chars().allMatch(Character::isDigit)) return Set.of(Long.parseLong(name));

		for (AtlasSource source : sources) {
			Optional<Set<Long>> found = source.ids(kind, name);
			if (found.isPresent()) return found.get();
		}

		return fromFiles(kind, name);
	}

	/**
	 * Looks a name up in the files of {@code atlas/} alone, past its sources, such as for the channel a declared
	 * channel of the same name takes over.
	 *
	 * @throws AtlasException when no file names it with the kind
	 */
	public @NotNull Set<Long> fromFiles(@NotNull AtlasKind kind, @NotNull String text) {
		String name = text.trim();
		if (!name.isEmpty() && name.chars().allMatch(Character::isDigit)) return Set.of(Long.parseLong(name));

		AtlasIndex.Entry entry = files.get().get(name)
				.orElseThrow(() -> new AtlasException("atlas has no name '" + name + "'"));
		Set<Long> ids = of(entry, kind);
		if (ids.isEmpty())
			throw new AtlasException("atlas: " + name + " names no " + kind.singular()
					+ " (it has: " + String.join(", ", entry.getIds().keySet()) + ")");

		return ids;
	}

	@Override
	public @NotNull Map<String, Set<Long>> names(@NotNull AtlasKind kind) {
		Map<String, Set<Long>> names = new TreeMap<>();
		files.get().getEntries().forEach((name, entry) -> {
			Set<Long> ids = of(entry, kind);
			if (!ids.isEmpty()) names.put(name, ids);
		});
		sources.forEach(source -> names.putAll(source.names(kind)));

		return Collections.unmodifiableMap(names);
	}

	@Override
	public @NotNull List<AtlasKind> kinds() {
		return kinds.all();
	}

	@Override
	public @NotNull Optional<AtlasKind> kind(@NotNull String key) {
		return kinds.find(key);
	}

	private static Set<Long> of(AtlasIndex.Entry entry, AtlasKind kind) {
		Set<Long> ids = new LinkedHashSet<>(entry.getIds().getOrDefault(kind.singular(), Set.of()));
		ids.addAll(entry.getIds().getOrDefault(kind.plural(), Set.of()));

		return Collections.unmodifiableSet(ids);
	}
}
