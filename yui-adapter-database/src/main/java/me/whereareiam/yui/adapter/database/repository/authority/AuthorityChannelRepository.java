package me.whereareiam.yui.adapter.database.repository.authority;

import me.whereareiam.yui.adapter.database.entity.authority.AuthorityChannelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_authority_channels} for {@code AuthorityPersistenceAdapter}.
 */
public interface AuthorityChannelRepository extends JpaRepository<AuthorityChannelEntity, String> {
}
