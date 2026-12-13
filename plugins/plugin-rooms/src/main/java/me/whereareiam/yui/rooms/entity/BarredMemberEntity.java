package me.whereareiam.yui.rooms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * A member a room's owner kicked, kept out while the room lives.
 */
@Getter
@Entity
@Table(name = "rooms_barred")
@IdClass(BarredMemberEntity.Key.class)
@NoArgsConstructor
@AllArgsConstructor
public class BarredMemberEntity {
	@Id
	@Column(name = "channel_id")
	private Long channelId;

	@Id
	@Column(name = "user_id")
	private Long userId;

	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private Long channelId;
		private Long userId;
	}
}
