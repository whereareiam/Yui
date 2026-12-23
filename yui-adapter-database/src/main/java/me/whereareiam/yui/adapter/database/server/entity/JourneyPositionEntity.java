package me.whereareiam.yui.adapter.database.server.entity;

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
import me.whereareiam.yui.api.journey.session.model.JourneyPosition;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.Serializable;
import java.time.Instant;

/**
 * A row of {@code yui_journey_positions}: where one member's journey stands, kept while it runs.
 */
@Getter
@Entity
@IdClass(JourneyPositionEntity.Key.class)
@Table(name = "yui_journey_positions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JourneyPositionEntity {
	@Id
	@Column(name = "journey_id", nullable = false, length = 64)
	private @NotNull String journeyId;

	@Id
	@Column(name = "participant_id", nullable = false)
	private long participantId;

	@Column(name = "step_id", nullable = false, length = 64)
	private @NotNull String stepId;

	@Column(name = "started_at", nullable = false)
	private @NotNull Instant startedAt;

	@Column(name = "answered_at", nullable = false)
	private @NotNull Instant answeredAt;

	/**
	 * @param position the position the row keeps
	 */
	public JourneyPositionEntity(@NotNull JourneyPosition position) {
		this.journeyId = position.getJourneyId();
		this.participantId = position.getParticipantId();
		this.stepId = position.getStepId();
		this.startedAt = position.getStartedAt();
		this.answeredAt = position.getAnsweredAt();
	}

	/**
	 * @return the position the row keeps
	 */
	public @NotNull JourneyPosition toPosition() {
		return new JourneyPosition(journeyId, participantId, stepId, startedAt, answeredAt);
	}

	/**
	 * The row's key: one position per journey and member.
	 */
	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		// Null only while Hibernate fills a key it made without arguments.
		private @Nullable String journeyId;
		private long participantId;
	}
}
