package me.whereareiam.yui.interests.entity;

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
 * An item a member picked, and whether its group is shown to them now: a picked item of a hidden group counts as not
 * picked until the group is shown again.
 */
@Getter
@Entity
@Table(name = "interests_item_picks")
@IdClass(ItemPickEntity.Key.class)
@NoArgsConstructor
@AllArgsConstructor
public class ItemPickEntity {
	@Id
	@Column(name = "user_id")
	private Long userId;

	@Id
	@Column(length = 64)
	private String item;

	@Column(nullable = false)
	private boolean shown;

	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private Long userId;
		private String item;
	}
}
