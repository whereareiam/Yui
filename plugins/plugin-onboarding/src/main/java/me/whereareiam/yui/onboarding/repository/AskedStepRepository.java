package me.whereareiam.yui.onboarding.repository;

import me.whereareiam.yui.onboarding.entity.AskedStepEntity;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

/**
 * The rows of {@code onboarding_asked_steps}, the steps each member was asked, as {@code AskedSteps} reads and writes
 * them.
 */
public interface AskedStepRepository extends Repository<AskedStepEntity, AskedStepEntity.Key> {
	List<AskedStepEntity> findByUserId(Long userId);

	boolean existsById(AskedStepEntity.Key key);

	Optional<AskedStepEntity> findById(AskedStepEntity.Key key);

	AskedStepEntity save(AskedStepEntity step);
}
