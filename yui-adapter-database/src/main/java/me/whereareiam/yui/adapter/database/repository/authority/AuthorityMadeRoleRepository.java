package me.whereareiam.yui.adapter.database.repository.authority;

import me.whereareiam.yui.adapter.database.entity.authority.AuthorityMadeRoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_authority_roles} for {@code AuthorityPersistenceAdapter}.
 */
public interface AuthorityMadeRoleRepository extends JpaRepository<AuthorityMadeRoleEntity, String> {
}
