package me.whereareiam.yui.adapter.database.server.repository;

import me.whereareiam.yui.adapter.database.server.entity.JourneyPositionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_journey_positions} for {@code JourneyPositionPersistenceAdapter}.
 */
public interface JourneyPositionRepository extends JpaRepository<JourneyPositionEntity, JourneyPositionEntity.Key> {
}
