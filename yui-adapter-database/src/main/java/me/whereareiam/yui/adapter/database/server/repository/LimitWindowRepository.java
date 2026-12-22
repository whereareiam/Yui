package me.whereareiam.yui.adapter.database.server.repository;

import me.whereareiam.yui.adapter.database.server.entity.LimitWindowEntity;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

/**
 * Reads and writes the rows of {@code yui_limits} for {@code LimitPersistenceAdapter}.
 */
public interface LimitWindowRepository extends JpaRepository<LimitWindowEntity, LimitWindowEntity.Key> {
	@Modifying
	@Query("DELETE FROM LimitWindowEntity kept WHERE kept.endsAt <= :now")
	int deleteEnded(@Param("now") @NotNull Instant now);
}
