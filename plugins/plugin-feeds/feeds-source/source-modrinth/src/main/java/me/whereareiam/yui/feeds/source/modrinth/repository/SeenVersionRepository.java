package me.whereareiam.yui.feeds.source.modrinth.repository;

import me.whereareiam.yui.feeds.source.modrinth.entity.SeenVersionEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The versions of the polled projects seen before.
 */
public interface SeenVersionRepository extends Repository<SeenVersionEntity, String> {
	List<SeenVersionEntity> findByProject(String project);

	SeenVersionEntity save(SeenVersionEntity version);
}
