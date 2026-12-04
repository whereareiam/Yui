package me.whereareiam.yui.interests.repository;

import me.whereareiam.yui.interests.entity.TopicPickEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The rows of {@code interests_picks}, the topics members picked, as {@code TopicPicks} reads and changes them: a
 * member's picks, one pick saved, one pick removed.
 */
public interface TopicPickRepository extends Repository<TopicPickEntity, TopicPickEntity.Key> {
	List<TopicPickEntity> findByUserId(Long userId);

	TopicPickEntity save(TopicPickEntity pick);

	void deleteById(TopicPickEntity.Key key);
}
