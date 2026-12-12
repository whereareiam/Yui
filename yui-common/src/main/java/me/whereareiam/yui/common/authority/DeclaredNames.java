package me.whereareiam.yui.common.authority;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.atlas.AtlasSource;
import me.whereareiam.yui.common.authority.file.ChannelsProvider;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The categories and channels of {@code channels/} as Atlas names: a category's key is a name of a category, a
 * channel's of a channel, with the id Yui made or took over, or none yet before it did. {@code audit.yml} may then say
 * {@code channel: audit} for a channel Yui keeps.
 */
@Component
@RequiredArgsConstructor
class DeclaredNames implements AtlasSource {
	private final @NotNull ChannelsProvider channels;
	private final @NotNull AuthorityPersistence persistence;

	@Override
	public @NotNull Optional<Set<Long>> ids(@NotNull AtlasKind kind, @NotNull String name) {
		return Optional.ofNullable(names(kind).get(name));
	}

	@Override
	public @NotNull Map<String, Set<Long>> names(@NotNull AtlasKind kind) {
		Set<String> keys = keys(kind, channels.get());
		if (keys.isEmpty()) return Map.of();

		Map<String, Long> made = persistence.madeChannels();
		Map<String, Set<Long>> names = new LinkedHashMap<>();
		for (String key : keys) {
			DeclaredKey stored = kind == DiscordKind.CATEGORY ? DeclaredKey.category(key) : DeclaredKey.channel(key);
			Long id = made.get(stored.stored());
			names.put(key, id == null ? Set.of() : Set.of(id));
		}

		return names;
	}

	private static Set<String> keys(AtlasKind kind, Channels declared) {
		if (kind == DiscordKind.CATEGORY) return declared.getCategories().keySet();
		if (kind != DiscordKind.CHANNEL) return Set.of();

		Set<String> keys = new HashSet<>(declared.getChannels().keySet());
		declared.getCategories().values().forEach(category -> keys.addAll(category.getChannels().keySet()));

		return keys;
	}
}
