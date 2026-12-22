package me.whereareiam.yui.adapter.database.server.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.JourneyPositionEntity;
import me.whereareiam.yui.adapter.database.server.repository.JourneyPositionRepository;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.persistence.core.JourneyPositionPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Keeps where each running journey stands in {@code yui_journey_positions}.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class JourneyPositionPersistenceAdapter implements JourneyPositionPersistence {
	private final @NotNull JourneyPositionRepository positions;

	@Override
	public void save(@NotNull JourneyPosition position) {
		positions.save(new JourneyPositionEntity(position));
	}

	@Override
	public void remove(@NotNull String journeyId, long participantId) {
		positions.deleteById(new JourneyPositionEntity.Key(journeyId, participantId));
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull List<JourneyPosition> all() {
		return positions.findAll().stream().map(JourneyPositionEntity::toPosition).toList();
	}
}
