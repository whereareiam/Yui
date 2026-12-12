package me.whereareiam.yui.common.audit;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.config.audit.AuditTrail;
import me.whereareiam.yui.api.persistence.core.AuditPersistence;
import me.whereareiam.yui.api.scheduler.Scheduler;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;

/**
 * Removes kept audit entries older than {@code store.keep}, once an hour. Without {@code keep}, entries stay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditRetention {
	private final @NotNull ObjectProvider<AuditTrail> trail;
	private final @NotNull ObjectProvider<AuditPersistence> persistence;
	private final @NotNull Scheduler scheduler;
	private final @NotNull Clock clock;

	@PostConstruct
	void schedule() {
		scheduler.every("remove old audit entries", Duration.ofMinutes(1), Duration.ofHours(1), this::removeOld);
	}

	void removeOld() {
		AuditTrail.Store store = trail.getObject().getStore();
		AuditPersistence kept = persistence.getIfAvailable();
		if (!store.isEnabled() || store.getKeep() == null || kept == null) return;

		int removed = kept.removeBefore(clock.instant().minusSeconds(store.getKeep().getSeconds()));
		if (removed > 0) log.info("[Audit] Removed {} kept entries older than {}", removed, store.getKeep());
	}
}
