package me.whereareiam.yui.adapter.database.server.repository.authority;

import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityChannelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_authority_channels} for {@code AuthorityPersistenceAdapter}.
 */
public interface AuthorityChannelRepository extends JpaRepository<AuthorityChannelEntity, String> {
}
