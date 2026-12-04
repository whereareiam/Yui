package me.whereareiam.yui.interests.repository;

import me.whereareiam.yui.interests.entity.TopicPickEntity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code interests_picks} in memory, for tests of what reads and changes the picks without a database.
 */
public final class InMemoryTopicPickRepository implements TopicPickRepository {
	private final Map<TopicPickEntity.Key, TopicPickEntity> rows = new LinkedHashMap<>();

	@Override
	public List<TopicPickEntity> findByUserId(Long userId) {
		return rows.values().stream().filter(pick -> pick.getUserId().equals(userId)).toList();
	}

	@Override
	public TopicPickEntity save(TopicPickEntity pick) {
		rows.put(new TopicPickEntity.Key(pick.getUserId(), pick.getTopic()), pick);

		return pick;
	}

	@Override
	public void deleteById(TopicPickEntity.Key key) {
		rows.remove(key);
	}
}
