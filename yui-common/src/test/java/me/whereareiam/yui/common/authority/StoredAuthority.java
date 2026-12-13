package me.whereareiam.yui.common.authority;

import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * {@link AuthorityPersistence} in memory, for Authority's tests.
 */
public final class StoredAuthority implements AuthorityPersistence {
	private final Map<String, Long> made = new LinkedHashMap<>();
	private final Map<String, Long> roles = new LinkedHashMap<>();
	private final Map<Long, Set<Long>> overwrites = new HashMap<>();
	private final Map<Long, Set<Long>> roleOverwrites = new HashMap<>();

	@Override
	public @NotNull Map<String, Long> madeChannels() {
		return Map.copyOf(made);
	}

	@Override
	public void madeChannel(@NotNull String key, long channel) {
		made.put(key, channel);
	}

	@Override
	public void forgetChannel(@NotNull String key) {
		made.remove(key);
	}

	@Override
	public @NotNull Map<String, Long> madeRoles() {
		return Map.copyOf(roles);
	}

	@Override
	public void madeRole(@NotNull String key, long role) {
		roles.put(key, role);
	}

	@Override
	public void forgetRole(@NotNull String key) {
		roles.remove(key);
	}

	@Override
	public @NotNull Set<Long> overwrites(long channel) {
		return Set.copyOf(overwrites.getOrDefault(channel, Set.of()));
	}

	@Override
	public void wroteOverwrites(long channel, @NotNull Set<Long> members) {
		overwrites.computeIfAbsent(channel, ignored -> new HashSet<>()).addAll(members);
	}

	@Override
	public void forgetOverwrites(long channel, @NotNull Set<Long> members) {
		overwrites.getOrDefault(channel, new HashSet<>()).removeAll(members);
	}

	@Override
	public @NotNull Set<Long> roleOverwrites(long channel) {
		return Set.copyOf(roleOverwrites.getOrDefault(channel, Set.of()));
	}

	@Override
	public void wroteRoleOverwrites(long channel, @NotNull Set<Long> roles) {
		roleOverwrites.computeIfAbsent(channel, ignored -> new HashSet<>()).addAll(roles);
	}

	@Override
	public void forgetRoleOverwrites(long channel, @NotNull Set<Long> roles) {
		roleOverwrites.getOrDefault(channel, new HashSet<>()).removeAll(roles);
	}

	@Override
	public void forgetChannelOverwrites(long channel) {
		overwrites.remove(channel);
		roleOverwrites.remove(channel);
	}

	@Override
	public @NotNull Set<Long> forgetMember(long member) {
		Set<Long> channels = new HashSet<>();
		overwrites.forEach((channel, members) -> {
			if (members.remove(member)) channels.add(channel);
		});
		return channels;
	}
}
