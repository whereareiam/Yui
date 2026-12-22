package me.whereareiam.yui.adapter.database.server.repository.authority;

import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityRoleOverwriteEntity;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Reads and writes the rows of {@code yui_authority_role_overwrites} for {@code AuthorityPersistenceAdapter}.
 */
public interface AuthorityRoleOverwriteRepository
		extends JpaRepository<AuthorityRoleOverwriteEntity, AuthorityRoleOverwriteEntity.Key> {
	@NotNull List<AuthorityRoleOverwriteEntity> findByChannelId(long channelId);

	void deleteByChannelId(long channelId);
}
