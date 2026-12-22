package me.whereareiam.yui.adapter.database.server.repository;

import me.whereareiam.yui.adapter.database.server.entity.AuditEntryEntity;
import me.whereareiam.yui.api.type.AuditCategory;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Reads and writes the rows of {@code yui_audit_entries} for {@code AuditPersistenceAdapter}: searches them newest
 * first and removes those older than the audit log keeps.
 */
public interface AuditEntryRepository extends JpaRepository<AuditEntryEntity, Long> {
	@Query("""
			select e from AuditEntryEntity e
			where e.category in :categories and e.entry like :pattern
			order by e.postedAt desc, e.id desc
			""")
	@NotNull List<AuditEntryEntity> search(
			@NotNull Collection<AuditCategory> categories,
			@NotNull String pattern,
			@NotNull Pageable page
	);

	@Modifying
	@Query("delete from AuditEntryEntity e where e.postedAt < :instant")
	int deleteBefore(@NotNull Instant instant);
}
