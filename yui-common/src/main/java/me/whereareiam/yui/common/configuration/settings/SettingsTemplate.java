package me.whereareiam.yui.common.configuration.settings;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.yui.api.model.config.Settings;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;

/**
 * The values a server's setting takes when no {@code settings.yml} names it.
 */
@Component
public class SettingsTemplate implements DefaultsProvider<Settings> {
	@Override
	public Settings supply(Settings settings) {
		settings.setLocale(DiscordLocale.ENGLISH_US);
		settings.setTimeZone(ZoneOffset.UTC);

		return settings;
	}
}
