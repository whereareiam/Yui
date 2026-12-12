package me.whereareiam.yui.assistant.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.Nullable;

/**
 * How an agent regards a member: their points, under the agent's name and the member's id.
 */
@Getter
@Entity
@Table(name = "assistant_standing")
@NoArgsConstructor
@AllArgsConstructor
public class StandingEntity {
	/**
	 * The agent's name and the member's id, as {@code <agent>:<member>}.
	 */
	@Id
	@Column(length = 96)
	private @Nullable String id;

	private int points;
}
