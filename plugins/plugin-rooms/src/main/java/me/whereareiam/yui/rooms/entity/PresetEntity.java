package me.whereareiam.yui.rooms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.rooms.model.Preset;

import java.io.Serializable;

/**
 * A setup a member saved by name.
 */
@Getter
@Entity
@Table(name = "rooms_presets")
@IdClass(PresetEntity.Key.class)
@NoArgsConstructor
@AllArgsConstructor
public class PresetEntity {
	/**
	 * The most characters of a preset's name.
	 */
	public static final int NAME_LENGTH = Preset.NAME_LENGTH;

	@Id
	@Column(name = "user_id")
	private Long userId;

	@Id
	@Column(name = "preset", length = NAME_LENGTH)
	private String preset;

	@Embedded
	private SetupColumns setup;

	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private Long userId;
		private String preset;
	}
}
