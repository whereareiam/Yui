package me.whereareiam.yui.adapter.database.server.repository.authority;

import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityOverwriteEntity;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Reads and writes the rows of {@code yui_authority_overwrites} for {@code AuthorityPersistenceAdapter}.
 */
public interface AuthorityOverwriteRepository extends JpaRepository<AuthorityOverwriteEntity, AuthorityOverwriteEntity.Key> {
	@NotNull List<AuthorityOverwriteEntity> findByChannelId(long channelId);

	@NotNull List<AuthorityOverwriteEntity> findByMemberId(long memberId);

	void deleteByChannelId(long channelId);
}
