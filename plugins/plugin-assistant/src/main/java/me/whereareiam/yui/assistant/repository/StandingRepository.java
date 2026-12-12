package me.whereareiam.yui.assistant.repository;

import me.whereareiam.yui.assistant.entity.StandingEntity;
import org.springframework.data.repository.Repository;

import java.util.Optional;

/**
 * Members' points per agent.
 */
public interface StandingRepository extends Repository<StandingEntity, String> {
	Optional<StandingEntity> findById(String id);

	StandingEntity save(StandingEntity standing);
}
