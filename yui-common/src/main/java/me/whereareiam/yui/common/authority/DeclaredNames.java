package me.whereareiam.yui.common.authority;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.atlas.AtlasSource;
import me.whereareiam.yui.common.atlas.file.AtlasProvider;
import me.whereareiam.yui.common.authority.file.ChannelsProvider;
import me.whereareiam.yui.common.authority.file.RolesProvider;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The categories and channels of {@code channels/} and the roles of {@code roles/} as Atlas names: a category's key
 * is a name of a category, a channel's of a channel, a role's of a role, with the id Yui made or took over. Before Yui
 * keeps it, a declaration that takes over ({@code id:}) stands for what it names, so {@code rules: { id: rules }} keeps
 * meaning the channel {@code atlas/} writes; one Yui is still to make stands for none yet. {@code audit.yml} may then say
 * {@code channel: audit} for a channel Yui keeps, and an interest {@code role: anvil} for a role it keeps.
 */
@Component
@RequiredArgsConstructor
class DeclaredNames implements AtlasSource {
	private final @NotNull ChannelsProvider channels;
	private final @NotNull RolesProvider roles;
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull AtlasProvider files;

	@Override
	public @NotNull Optional<Set<Long>> ids(@NotNull AtlasKind kind, @NotNull String name) {
		return Optional.ofNullable(names(kind).get(name));
	}

	@Override
	public @NotNull Map<String, Set<Long>> names(@NotNull AtlasKind kind) {
		if (kind == DiscordKind.ROLE) return roles();

		Map<String, String> declared = declared(kind, channels.get());
		if (declared.isEmpty()) return Map.of();

		Map<String, Long> kept = persistence.madeChannels();
		Map<String, Set<Long>> names = new LinkedHashMap<>();
		declared.forEach((key, takesOver) -> {
			DeclaredKey stored = kind == DiscordKind.CATEGORY ? DeclaredKey.category(key) : DeclaredKey.channel(key);
			Long id = kept.get(stored.stored());
			names.put(key, id != null ? Set.of(id) : takenOver(kind, takesOver));
		});

		return names;
	}

	// Each declared role by its key, with the id Yui kept, or the role its id: takes over before Yui keeps it.
	private Map<String, Set<Long>> roles() {
		Map<String, Long> kept = persistence.madeRoles();
		Map<String, Set<Long>> names = new LinkedHashMap<>();
		roles.get().all().forEach((key, role) -> {
			Long id = kept.get(key);
			names.put(key, id != null ? Set.of(id) : takenOver(DiscordKind.ROLE, role.getId()));
		});

		return names;
	}

	// The channel a declaration takes over, by id or by a name of atlas/; none for one Yui is still to make.
	private Set<Long> takenOver(AtlasKind kind, @Nullable String reference) {
		if (reference == null || reference.isBlank()) return Set.of();

		String text = reference.trim();
		if (text.chars().allMatch(Character::isDigit)) return Set.of(Long.parseLong(text));

		return files.get().get(text).map(entry -> entry.ids(kind)).orElse(Set.of());
	}

	// Each declared key of the kind, with what it takes over (its id:), null for one Yui makes.
	private static Map<String, String> declared(AtlasKind kind, Channels declared) {
		Map<String, String> keys = new HashMap<>();
		if (kind == DiscordKind.CATEGORY) {
			declared.getCategories().forEach((key, category) -> keys.put(key, category.getId()));
			return keys;
		}
		if (kind != DiscordKind.CHANNEL) return keys;

		declared.getChannels().forEach((key, channel) -> keys.put(key, channel.getId()));
		declared.getCategories().values()
				.forEach(category -> category.getChannels().forEach((key, channel) -> keys.put(key, channel.getId())));

		return keys;
	}
}
