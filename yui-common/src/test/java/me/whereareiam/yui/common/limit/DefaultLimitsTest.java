package me.whereareiam.yui.common.limit;

import me.whereareiam.yui.api.limit.Allowance;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cooldowns and quotas, in memory and stored: a window starts with a use, counts uses until it ends, and a stored one
 * outlives the limits that kept it.
 */
class DefaultLimitsTest {
	private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

	private final MutableClock clock = MutableClock.of(NOON, ZoneOffset.UTC);
	private final Windows windows = new Windows();

	@Test
	void aCooldown_HoldsTheNextUseBackUntilItsWindowEnds() {
		DefaultLimits limits = limits(false);
		Limit cooldown = Limit.cooldown("command:clear", Duration.ofSeconds(10));

		assertTrue(limits.take(cooldown, 1L).allowed());
		clock.add(Duration.ofSeconds(3));

		assertEquals(new Allowance.Waiting(NOON.plusSeconds(10)), limits.take(cooldown, 1L));
		assertEquals(8, ((Allowance.Waiting) limits.check(cooldown, 1L)).secondsLeft(clock.instant()));
		assertTrue(limits.take(cooldown, 2L).allowed());

		clock.add(Duration.ofSeconds(8));
		assertTrue(limits.take(cooldown, 1L).allowed());
	}

	@Test
	void aQuota_AllowsItsUsesInOneWindow() {
		DefaultLimits limits = limits(false);
		Limit quota = Limit.quota("assistant:questions", 2, Duration.ofHours(1));

		assertTrue(limits.take(quota, 1L).allowed());
		assertTrue(limits.take(quota, 1L).allowed());
		assertFalse(limits.take(quota, 1L).allowed());

		clock.add(Duration.ofHours(1));
		assertTrue(limits.take(quota, 1L).allowed());
	}

	@Test
	void check_UsesNothing() {
		DefaultLimits limits = limits(false);
		Limit cooldown = Limit.cooldown("conversation:onboarding", Duration.ofMinutes(5));

		assertTrue(limits.check(cooldown, 1L).allowed());
		assertTrue(limits.take(cooldown, 1L).allowed());
		assertFalse(limits.check(cooldown, 1L).allowed());
	}

	@Test
	void aStoredLimit_OutlivesTheLimitsThatKeptIt() {
		Limit cooldown = Limit.cooldown("conversation:onboarding", Duration.ofMinutes(5)).stored();
		limits(true).take(cooldown, 1L);

		DefaultLimits restarted = limits(true);

		assertEquals(new Allowance.Waiting(NOON.plusSeconds(300)), restarted.check(cooldown, 1L));
		assertEquals(Map.of("conversation:onboarding 1", new LimitPersistence.Window(NOON.plusSeconds(300), 1)), windows.kept);
	}

	@Test
	void aLimitInMemory_IsNotStored() {
		limits(true).take(Limit.cooldown("command:clear", Duration.ofSeconds(10)), 1L);

		assertEquals(Map.of(), windows.kept);
	}

	@Test
	void prune_ForgetsTheStoredWindowsThatEnded() {
		windows.save("conversation:onboarding", 1L, new LimitPersistence.Window(NOON.minusSeconds(1), 1));
		windows.save("conversation:onboarding", 2L, new LimitPersistence.Window(NOON.plusSeconds(1), 1));

		limits(true).prune();

		assertEquals(Map.of("conversation:onboarding 2", new LimitPersistence.Window(NOON.plusSeconds(1), 1)), windows.kept);
	}

	private DefaultLimits limits(boolean database) {
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		if (database) beans.addBean("limits", windows);

		return new DefaultLimits(beans.getBeanProvider(LimitPersistence.class), clock);
	}

	/** The table of stored windows, as a map. */
	private static final class Windows implements LimitPersistence {
		private final Map<String, Window> kept = new HashMap<>();

		@Override
		public @NotNull Optional<Window> find(@NotNull String bucket, long subject) {
			return Optional.ofNullable(kept.get(bucket + " " + subject));
		}

		@Override
		public void save(@NotNull String bucket, long subject, @NotNull Window window) {
			kept.put(bucket + " " + subject, window);
		}

		@Override
		public int prune(@NotNull Instant now) {
			int before = kept.size();
			kept.values().removeIf(window -> !window.getEndsAt().isAfter(now));

			return before - kept.size();
		}
	}
}
