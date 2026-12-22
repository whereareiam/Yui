package me.whereareiam.yui.adapter.database.server.entity.authority;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * A row of {@code yui_authority_role_overwrites}: a role whose permission overwrite on a channel Yui wrote.
 */
@Getter
@Entity
@AllArgsConstructor
@IdClass(AuthorityRoleOverwriteEntity.Key.class)
@Table(name = "yui_authority_role_overwrites")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthorityRoleOverwriteEntity {
	@Id
	@Column(name = "channel_id", nullable = false)
	private long channelId;

	@Id
	@Column(name = "role_id", nullable = false)
	private long roleId;

	/**
	 * The row's key: one overwrite per channel and role.
	 */
	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private long channelId;
		private long roleId;
	}
}
