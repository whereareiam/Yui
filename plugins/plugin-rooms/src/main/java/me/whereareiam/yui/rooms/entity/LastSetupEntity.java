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
 * A member's last setup, which their next room starts from.
 */
@Getter
@Entity
@Table(name = "rooms_last_setups")
@NoArgsConstructor
@AllArgsConstructor
public class LastSetupEntity {
	@Id
	@Column(name = "user_id")
	private Long userId;

	@Embedded
	private SetupColumns setup;
}
