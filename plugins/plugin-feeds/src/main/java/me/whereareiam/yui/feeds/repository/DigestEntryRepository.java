package me.whereareiam.yui.feeds.repository;

import me.whereareiam.yui.feeds.entity.DigestEntryEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * What the routes with a digest gathered.
 */
public interface DigestEntryRepository extends Repository<DigestEntryEntity, String> {
	List<DigestEntryEntity> findByRouteOrderByReceivedAtAsc(String route);

	DigestEntryEntity save(DigestEntryEntity entry);

	void deleteAll(Iterable<? extends DigestEntryEntity> entries);
}
