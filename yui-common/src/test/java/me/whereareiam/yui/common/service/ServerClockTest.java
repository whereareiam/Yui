package me.whereareiam.yui.common.service;

import me.whereareiam.yui.api.model.config.settings.Settings;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Yui's clock is in the server's zone, as settings.yml says it now.
 */
class ServerClockTest {
	@Test
	void theZone_IsSettingsYmlsTimeZone_AsItIsNow() {
		Settings settings = new Settings();
		settings.setTimeZone(ZoneId.of("Europe/Berlin"));
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("settings", settings);
		ServerClock clock = new ServerClock(beans.getBeanProvider(Settings.class));

		assertEquals(ZoneId.of("Europe/Berlin"), clock.getZone());

		settings.setTimeZone(ZoneId.of("Asia/Tokyo"));

		assertEquals(ZoneId.of("Asia/Tokyo"), clock.getZone());
	}
}
