package me.whereareiam.yui.rooms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A room that is open: its setup and lock. Its owner and invited members are its conversation's people.
 */
@Getter
@Entity
@Table(name = "rooms_rooms")
@NoArgsConstructor
@AllArgsConstructor
public class RoomEntity {
	@Id
	@Column(name = "channel_id")
	private Long channelId;

	@Column(nullable = false)
	private boolean locked;

	@Embedded
	private SetupColumns setup;
}
