package me.whereareiam.yui.adapter.database.server.repository.authority;

import me.whereareiam.yui.adapter.database.server.entity.authority.AuthorityMadeRoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_authority_roles} for {@code AuthorityPersistenceAdapter}.
 */
public interface AuthorityMadeRoleRepository extends JpaRepository<AuthorityMadeRoleEntity, String> {
}
