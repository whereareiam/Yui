package me.whereareiam.yui.interests.repository;

import me.whereareiam.yui.interests.entity.ItemPickEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The rows of {@code interests_item_picks}, the items members picked, as {@code ItemPicks} reads and writes them.
 */
public interface ItemPickRepository extends Repository<ItemPickEntity, ItemPickEntity.Key> {
	List<ItemPickEntity> findByUserId(Long userId);

	ItemPickEntity save(ItemPickEntity pick);

	void deleteById(ItemPickEntity.Key key);
}
