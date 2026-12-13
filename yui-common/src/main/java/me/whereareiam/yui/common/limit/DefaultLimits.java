package me.whereareiam.yui.common.limit;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.limit.Allowance;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.limit.Limits;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.persistence.core.LimitPersistence.Window;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the windows of limits: a stored limit's in the database, where Yui has one, the others in memory, where an
 * ended window leaves at the next take. A take reads and writes its window at once, so two takes at the same moment
 * never both pass when only one was left.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultLimits implements Limits {
	private final Map<Key, Window> memory = new ConcurrentHashMap<>();
	private final @NotNull ObjectProvider<LimitPersistence> persistence;
	private final @NotNull Clock clock;

	/**
	 * Forgets the stored windows that ended while Yui was not running.
	 */
	@PostConstruct
	public void prune() {
		LimitPersistence stored = persistence.getIfAvailable();
		if (stored == null) return;

		int pruned = stored.prune(clock.instant());
		if (pruned > 0) log.debug("[Limits] Forgot {} windows that ended", pruned);
	}

	@Override
	public @NotNull Allowance check(@NotNull Limit limit, @NotNull Subject subject) {
		return LimitWindows.allowance(limit, find(limit, subject), clock.instant());
	}

	@Override
	public synchronized @NotNull Allowance take(@NotNull Limit limit, @NotNull Subject subject, long amount) {
		if (amount < 1) throw new IllegalArgumentException("A take is of at least one, not " + amount);

		Instant now = clock.instant();
		Window window = find(limit, subject);
		Allowance allowance = LimitWindows.allowance(limit, window, now);
		if (!allowance.allowed()) return allowance;

		save(limit, subject, LimitWindows.taken(limit, window, amount, now), now);

		return allowance;
	}

	private @Nullable Window find(Limit limit, Subject subject) {
		LimitPersistence stored = store(limit);
		if (stored == null) return memory.get(new Key(limit.getBucket(), subject));

		return stored.find(limit.getBucket(), subject).orElse(null);
	}

	private void save(Limit limit, Subject subject, Window window, Instant now) {
		LimitPersistence stored = store(limit);
		if (stored != null) {
			stored.save(limit.getBucket(), subject, window);
			return;
		}

		memory.values().removeIf(kept -> LimitWindows.ended(kept, now));
		memory.put(new Key(limit.getBucket(), subject), window);
	}

	private @Nullable LimitPersistence store(Limit limit) {
		return limit.isStored() ? persistence.getIfAvailable() : null;
	}

	private record Key(String bucket, Subject subject) {
	}
}
