package me.whereareiam.yui.api.persistence.core;

import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Keeps where each running journey stands, one position per journey and member, so that a journey is resumed after
 * Yui restarts.
 */
public interface JourneyPositionPersistence {
	/**
	 * @param position the position to keep, replacing the one of its journey and member
	 */
	void save(@NotNull JourneyPosition position);

	/**
	 * @param journeyId     the journey
	 * @param participantId the member
	 */
	void remove(@NotNull String journeyId, long participantId);

	/**
	 * @return every kept position
	 */
	@NotNull List<JourneyPosition> all();
}
