package me.whereareiam.yui.adapter.command.permission;

import me.whereareiam.yui.api.exception.command.CooldownActiveException;
import me.whereareiam.yui.api.model.command.CommandCooldown;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.common.limit.DefaultLimits;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.threeten.extra.MutableClock;

import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommandCooldownsTest {
	private final MutableClock clock = MutableClock.of(Instant.parse("2026-11-13T12:00:00Z"), ZoneOffset.UTC);
	private final CommandCooldowns cooldowns = new CommandCooldowns(
			new DefaultLimits(new StaticListableBeanFactory().getBeanProvider(LimitPersistence.class), clock), clock);
	private final CommandCooldown tenSeconds = new CommandCooldown(true, Duration.ofSeconds(10), null);

	@Test
	void aSecondUse_WithinTheCooldown_IsHeldBack() {
		cooldowns.start(1L, "clear", tenSeconds);
		clock.add(java.time.Duration.ofSeconds(3));

		CooldownActiveException held = assertThrows(CooldownActiveException.class, () -> cooldowns.start(1L, "clear", tenSeconds));
		assertEquals(8, held.getSecondsLeft());
	}

	@Test
	void aUse_AfterTheCooldown_Runs() {
		cooldowns.start(1L, "clear", tenSeconds);
		clock.add(java.time.Duration.ofSeconds(11));

		assertDoesNotThrow(() -> cooldowns.start(1L, "clear", tenSeconds));
	}

	@Test
	void commandsOfOneGroup_ShareTheirWait() {
		CommandCooldown grouped = new CommandCooldown(true, Duration.ofSeconds(10), "moderation");
		cooldowns.start(1L, "clear", grouped);

		assertThrows(CooldownActiveException.class, () -> cooldowns.start(1L, "ban", grouped));
		assertDoesNotThrow(() -> cooldowns.start(2L, "ban", grouped));
	}

	@Test
	void aDisabledCooldown_NeverHoldsBack() {
		CommandCooldown disabled = new CommandCooldown(false, Duration.ofSeconds(10), null);
		cooldowns.start(1L, "clear", disabled);

		assertDoesNotThrow(() -> cooldowns.start(1L, "clear", disabled));
	}
}
