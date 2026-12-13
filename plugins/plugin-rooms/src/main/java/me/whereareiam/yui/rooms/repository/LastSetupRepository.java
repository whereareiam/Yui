package me.whereareiam.yui.rooms.repository;

import me.whereareiam.yui.rooms.entity.LastSetupEntity;
import org.springframework.data.repository.Repository;

import java.util.Optional;

/**
 * The rows of {@code rooms_last_setups}, each member's last setup.
 */
public interface LastSetupRepository extends Repository<LastSetupEntity, Long> {
	Optional<LastSetupEntity> findById(Long userId);

	LastSetupEntity save(LastSetupEntity setup);
}
