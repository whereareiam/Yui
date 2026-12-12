package me.whereareiam.yui.api.atlas;

import me.whereareiam.yui.api.exception.AtlasException;
import me.whereareiam.yui.api.type.DiscordKind;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * {@link Atlas} without files, for the tests of Yui and its plugins: names are given in code, ids stand for
 * themselves, and Discord's kinds are the only kinds.
 *
 * <pre>{@code
 * Atlas atlas = MappedAtlas.empty().with("staff", DiscordKind.ROLE, 1L, 2L);
 * }</pre>
 */
public final class MappedAtlas implements Atlas {
	private final Map<String, Map<AtlasKind, Set<Long>>> names = new TreeMap<>();

	private MappedAtlas() {
	}

	/**
	 * @return an Atlas that knows no name
	 */
	public static @NotNull MappedAtlas empty() {
		return new MappedAtlas();
	}

	/**
	 * Gives a name ids of a kind.
	 *
	 * @return this Atlas
	 */
	public @NotNull MappedAtlas with(@NotNull String name, @NotNull AtlasKind kind, long... ids) {
		Set<Long> given = new LinkedHashSet<>();
		Arrays.stream(ids).forEach(given::add);
		names.computeIfAbsent(name, ignored -> new LinkedHashMap<>()).put(kind, Collections.unmodifiableSet(given));

		return this;
	}

	@Override
	public @NotNull Set<Long> ids(@NotNull AtlasRef ref) {
		return ids(ref.kind(), ref.getText());
	}

	@Override
	public long id(@NotNull AtlasRef ref) {
		Set<Long> ids = ids(ref);
		if (ids.size() != 1) throw new AtlasException("atlas: " + ref + " stands for " + ids.size() + " where one goes");

		return ids.iterator().next();
	}

	@Override
	public @NotNull Set<Long> ids(@NotNull AtlasKind kind, @NotNull String text) {
		if (!text.isEmpty() && text.chars().allMatch(Character::isDigit)) return Set.of(Long.parseLong(text));

		Set<Long> ids = names.getOrDefault(text, Map.of()).get(kind);
		if (ids == null) throw new AtlasException("atlas has no " + kind.singular() + " named '" + text + "'");

		return ids;
	}

	@Override
	public @NotNull Map<String, Set<Long>> names(@NotNull AtlasKind kind) {
		Map<String, Set<Long>> found = new TreeMap<>();
		names.forEach((name, kinds) -> {
			if (kinds.containsKey(kind)) found.put(name, kinds.get(kind));
		});

		return found;
	}

	@Override
	public @NotNull List<AtlasKind> kinds() {
		return List.of(DiscordKind.values());
	}

	@Override
	public @NotNull Optional<AtlasKind> kind(@NotNull String key) {
		return Arrays.stream(DiscordKind.values())
				.filter(kind -> kind.singular().equals(key) || kind.plural().equals(key))
				.map(AtlasKind.class::cast)
				.findFirst();
	}
}
