package me.whereareiam.yui.adapter.database.server.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityChannelEntity;
import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityMadeRoleEntity;
import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityOverwriteEntity;
import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityRoleOverwriteEntity;
import me.whereareiam.yui.adapter.database.server.repository.authority.AuthorityChannelRepository;
import me.whereareiam.yui.adapter.database.server.repository.authority.AuthorityMadeRoleRepository;
import me.whereareiam.yui.adapter.database.server.repository.authority.AuthorityOverwriteRepository;
import me.whereareiam.yui.adapter.database.server.repository.authority.AuthorityRoleOverwriteRepository;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Keeps the channels Yui made in {@code yui_authority_channels}, the roles in {@code yui_authority_roles}, and the
 * overwrites it wrote in
 * {@code yui_authority_overwrites}, of members, and {@code yui_authority_role_overwrites}, of roles.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class AuthorityPersistenceAdapter implements AuthorityPersistence {
	private final @NotNull AuthorityChannelRepository channels;
	private final @NotNull AuthorityMadeRoleRepository roles;
	private final @NotNull AuthorityOverwriteRepository overwrites;
	private final @NotNull AuthorityRoleOverwriteRepository roleOverwrites;

	@Override
	@Transactional(readOnly = true)
	public @NotNull Map<String, Long> madeChannels() {
		return channels.findAll().stream().collect(Collectors.toMap(
				AuthorityChannelEntity::getKey, AuthorityChannelEntity::getChannelId, (first, second) -> first, LinkedHashMap::new
		));
	}

	@Override
	public void madeChannel(@NotNull String key, long channel) {
		channels.save(new AuthorityChannelEntity(key, channel));
	}

	@Override
	public void forgetChannel(@NotNull String key) {
		channels.deleteById(key);
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull Map<String, Long> madeRoles() {
		return roles.findAll().stream().collect(Collectors.toMap(
				AuthorityMadeRoleEntity::getKey, AuthorityMadeRoleEntity::getRoleId, (first, second) -> first, LinkedHashMap::new
		));
	}

	@Override
	public void madeRole(@NotNull String key, long role) {
		roles.save(new AuthorityMadeRoleEntity(key, role));
	}

	@Override
	public void forgetRole(@NotNull String key) {
		roles.deleteById(key);
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull Set<Long> overwrites(long channel) {
		return overwrites.findByChannelId(channel).stream().map(AuthorityOverwriteEntity::getMemberId).collect(Collectors.toSet());
	}

	@Override
	public void wroteOverwrites(long channel, @NotNull Set<Long> members) {
		overwrites.saveAll(members.stream().map(member -> new AuthorityOverwriteEntity(channel, member)).toList());
	}

	@Override
	public void forgetOverwrites(long channel, @NotNull Set<Long> members) {
		overwrites.deleteAllById(members.stream().map(member -> new AuthorityOverwriteEntity.Key(channel, member)).toList());
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull Set<Long> roleOverwrites(long channel) {
		return roleOverwrites.findByChannelId(channel).stream().map(AuthorityRoleOverwriteEntity::getRoleId).collect(Collectors.toSet());
	}

	@Override
	public void wroteRoleOverwrites(long channel, @NotNull Set<Long> roles) {
		roleOverwrites.saveAll(roles.stream().map(role -> new AuthorityRoleOverwriteEntity(channel, role)).toList());
	}

	@Override
	public void forgetRoleOverwrites(long channel, @NotNull Set<Long> roles) {
		roleOverwrites.deleteAllById(roles.stream().map(role -> new AuthorityRoleOverwriteEntity.Key(channel, role)).toList());
	}

	@Override
	public void forgetChannelOverwrites(long channel) {
		overwrites.deleteByChannelId(channel);
		roleOverwrites.deleteByChannelId(channel);
	}

	@Override
	public @NotNull Set<Long> forgetMember(long member) {
		var kept = overwrites.findByMemberId(member);
		overwrites.deleteAll(kept);

		return kept.stream().map(AuthorityOverwriteEntity::getChannelId).collect(Collectors.toSet());
	}
}
