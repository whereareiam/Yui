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
 * A row of {@code yui_authority_overwrites}: a member whose permission overwrite on a channel Yui wrote.
 */
@Getter
@Entity
@AllArgsConstructor
@IdClass(AuthorityOverwriteEntity.Key.class)
@Table(name = "yui_authority_overwrites")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthorityOverwriteEntity {
	@Id
	@Column(name = "channel_id", nullable = false)
	private long channelId;

	@Id
	@Column(name = "member_id", nullable = false)
	private long memberId;

	/**
	 * The row's key: one overwrite per channel and member.
	 */
	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private long channelId;
		private long memberId;
	}
}
