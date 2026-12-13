package me.whereareiam.yui.common.limit;

import me.whereareiam.yui.api.limit.Allowance;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.limit.Subject;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cooldowns and quotas, in memory and stored: a window starts with a take, counts what is taken until it ends, and a
 * stored one outlives the limits that kept it; a member's window and a shared one are kept apart.
 */
class DefaultLimitsTest {
	private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");
	private static final Subject FIRST = Subject.member(1L);
	private static final Subject SECOND = Subject.member(2L);

	private final MutableClock clock = MutableClock.of(NOON, ZoneOffset.UTC);
	private final Windows windows = new Windows();

	@Test
	void aCooldown_HoldsTheNextUseBackUntilItsWindowEnds() {
		DefaultLimits limits = limits(false);
		Limit cooldown = Limit.cooldown("command:clear", Duration.ofSeconds(10));

		assertTrue(limits.take(cooldown, FIRST).allowed());
		clock.add(Duration.ofSeconds(3));

		assertEquals(new Allowance.Waiting(NOON.plusSeconds(10)), limits.take(cooldown, FIRST));
		assertEquals(8, ((Allowance.Waiting) limits.check(cooldown, FIRST)).secondsLeft(clock.instant()));
		assertTrue(limits.take(cooldown, SECOND).allowed());

		clock.add(Duration.ofSeconds(8));
		assertTrue(limits.take(cooldown, FIRST).allowed());
	}

	@Test
	void aQuota_AllowsItsUsesInOneWindow() {
		DefaultLimits limits = limits(false);
		Limit quota = Limit.quota("assistant:questions", 2, Duration.ofHours(1));

		assertTrue(limits.take(quota, FIRST).allowed());
		assertTrue(limits.take(quota, FIRST).allowed());
		assertFalse(limits.take(quota, FIRST).allowed());

		clock.add(Duration.ofHours(1));
		assertTrue(limits.take(quota, FIRST).allowed());
	}

	@Test
	void anAmount_CountsWholeAndTheLastTakeMayGoPastTheLimit() {
		DefaultLimits limits = limits(false);
		Limit tokens = Limit.quota("assistant:tokens", 1000, Duration.ofDays(1));

		assertTrue(limits.take(tokens, FIRST, 600).allowed());
		assertTrue(limits.check(tokens, FIRST).allowed());
		assertTrue(limits.take(tokens, FIRST, 30_000).allowed());

		assertEquals(new Allowance.Waiting(NOON.plus(Duration.ofDays(1))), limits.check(tokens, FIRST));
		assertFalse(limits.take(tokens, FIRST, 1).allowed());
	}

	@Test
	void aSharedSubject_IsKeptApartFromItsMembers() {
		DefaultLimits limits = limits(false);
		Limit answers = Limit.quota("assistant:answers", 2, Duration.ofDays(1));
		Subject agent = Subject.shared("assistant:agent:helper");

		assertTrue(limits.take(answers, agent, 2).allowed());

		assertFalse(limits.check(answers, Subject.shared("assistant:agent:helper")).allowed());
		assertTrue(limits.check(answers, FIRST).allowed());
	}

	@Test
	void take_OfLessThanOne_Fails() {
		DefaultLimits limits = limits(false);
		Limit tokens = Limit.quota("assistant:tokens", 1000, Duration.ofDays(1));

		assertThrows(IllegalArgumentException.class, () -> limits.take(tokens, FIRST, 0));
	}

	@Test
	void check_UsesNothing() {
		DefaultLimits limits = limits(false);
		Limit cooldown = Limit.cooldown("conversation:onboarding", Duration.ofMinutes(5));

		assertTrue(limits.check(cooldown, FIRST).allowed());
		assertTrue(limits.take(cooldown, FIRST).allowed());
		assertFalse(limits.check(cooldown, FIRST).allowed());
	}

	@Test
	void aStoredLimit_OutlivesTheLimitsThatKeptIt() {
		Limit cooldown = Limit.cooldown("conversation:onboarding", Duration.ofMinutes(5)).stored();
		limits(true).take(cooldown, FIRST);

		DefaultLimits restarted = limits(true);

		assertEquals(new Allowance.Waiting(NOON.plusSeconds(300)), restarted.check(cooldown, FIRST));
		LimitPersistence.Window kept = new LimitPersistence.Window(NOON.plusSeconds(300), 1);
		assertEquals(Map.of("conversation:onboarding member 1", kept), windows.kept);
	}

	@Test
	void aLimitInMemory_IsNotStored() {
		limits(true).take(Limit.cooldown("command:clear", Duration.ofSeconds(10)), FIRST);

		assertEquals(Map.of(), windows.kept);
	}

	@Test
	void prune_ForgetsTheStoredWindowsThatEnded() {
		windows.save("conversation:onboarding", FIRST, new LimitPersistence.Window(NOON.minusSeconds(1), 1));
		windows.save("conversation:onboarding", SECOND, new LimitPersistence.Window(NOON.plusSeconds(1), 1));

		limits(true).prune();

		LimitPersistence.Window kept = new LimitPersistence.Window(NOON.plusSeconds(1), 1);
		assertEquals(Map.of("conversation:onboarding member 2", kept), windows.kept);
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
		public @NotNull Optional<Window> find(@NotNull String bucket, @NotNull Subject subject) {
			return Optional.ofNullable(kept.get(key(bucket, subject)));
		}

		@Override
		public void save(@NotNull String bucket, @NotNull Subject subject, @NotNull Window window) {
			kept.put(key(bucket, subject), window);
		}

		@Override
		public int prune(@NotNull Instant now) {
			int before = kept.size();
			kept.values().removeIf(window -> !window.getEndsAt().isAfter(now));

			return before - kept.size();
		}

		private static String key(String bucket, Subject subject) {
			return bucket + " " + switch (subject) {
				case Subject.Member member -> "member " + member.getId();
				case Subject.Shared shared -> "shared " + shared.getName();
			};
		}
	}
}
