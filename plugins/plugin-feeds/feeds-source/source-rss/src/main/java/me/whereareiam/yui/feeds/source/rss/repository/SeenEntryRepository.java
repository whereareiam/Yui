package me.whereareiam.yui.feeds.source.rss.repository;

import me.whereareiam.yui.feeds.source.rss.entity.SeenEntryEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The entries of the polled feeds seen before.
 */
public interface SeenEntryRepository extends Repository<SeenEntryEntity, String> {
	List<SeenEntryEntity> findByFeed(String feed);

	SeenEntryEntity save(SeenEntryEntity entry);
}
