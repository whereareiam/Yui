package me.whereareiam.yui.common.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.config.settings.Settings;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Yui's clock: the system's time, in the server's zone, {@code settings.yml}'s {@code time-zone}, read on each use, so
 * {@code /yui reload} moves it. Conditions about the time and the date hold in this zone, and what tells the time of
 * day uses it.
 */
@RequiredArgsConstructor
public final class ServerClock extends Clock {
	private final @NotNull ObjectProvider<Settings> settings;

	@Override
	public @NotNull ZoneId getZone() {
		return settings.getObject().getTimeZone();
	}

	@Override
	public @NotNull Clock withZone(@NotNull ZoneId zone) {
		return Clock.system(zone);
	}

	@Override
	public @NotNull Instant instant() {
		return Instant.now();
	}
}
