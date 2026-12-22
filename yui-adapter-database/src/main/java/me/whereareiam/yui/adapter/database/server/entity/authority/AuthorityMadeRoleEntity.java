package me.whereareiam.yui.adapter.database.server.entity.authority;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * A row of {@code yui_authority_roles}: a role Yui made or took over for a key of {@code roles/}.
 */
@Getter
@Entity
@AllArgsConstructor
@Table(name = "yui_authority_roles")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthorityMadeRoleEntity {
	@Id
	@Column(name = "declared_key", nullable = false, length = 128)
	private @NotNull String key;

	@Column(name = "role_id", nullable = false)
	private long roleId;
}
