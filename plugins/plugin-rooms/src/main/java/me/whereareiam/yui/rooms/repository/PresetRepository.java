package me.whereareiam.yui.rooms.repository;

import me.whereareiam.yui.rooms.entity.PresetEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The rows of {@code rooms_presets}, the setups members saved by name.
 */
public interface PresetRepository extends Repository<PresetEntity, PresetEntity.Key> {
	List<PresetEntity> findByUserIdOrderByPreset(Long userId);

	PresetEntity save(PresetEntity preset);

	void deleteById(PresetEntity.Key key);
}
