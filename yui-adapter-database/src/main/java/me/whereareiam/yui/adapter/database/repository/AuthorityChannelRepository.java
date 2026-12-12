package me.whereareiam.yui.adapter.database.repository;

import me.whereareiam.yui.adapter.database.entity.AuthorityChannelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_authority_channels} for {@code AuthorityPersistenceAdapter}.
 */
public interface AuthorityChannelRepository extends JpaRepository<AuthorityChannelEntity, String> {
}
