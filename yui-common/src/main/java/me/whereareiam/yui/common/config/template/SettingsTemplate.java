package me.whereareiam.yui.common.config.template;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.model.config.settings.UpdaterSettings;
import me.whereareiam.yui.api.model.config.settings.WebSettings;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.update.UpdateCheck;
import me.whereareiam.yui.api.type.update.UpdateWarning;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.stereotype.Component;

import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;

/**
 * The values a {@code settings.yml} setting takes when the file does not name it. The token and the guild have none:
 * Yui does not start until the file names them.
 */
@Component
public class SettingsTemplate implements DefaultsProvider<Settings> {
	@Override
	public Settings supply(Settings settings) {
		settings.setIntents(List.of(
				GatewayIntent.GUILD_MESSAGES,
				GatewayIntent.MESSAGE_CONTENT,
				GatewayIntent.GUILD_MEMBERS,
				GatewayIntent.GUILD_PRESENCES,
				GatewayIntent.GUILD_VOICE_STATES,
				GatewayIntent.GUILD_EXPRESSIONS,
				GatewayIntent.SCHEDULED_EVENTS
		));
		settings.setLocale(DiscordLocale.ENGLISH_US);
		settings.setTimeZone(ZoneOffset.UTC);
		settings.setUpdater(updater());
		settings.setWeb(web());

		return settings;
	}

	private static UpdaterSettings updater() {
		UpdaterSettings updater = new UpdaterSettings();
		updater.setInterval(Duration.parse("1d"));
		updater.setCheck(EnumSet.allOf(UpdateCheck.class));
		updater.setWarn(EnumSet.allOf(UpdateWarning.class));

		return updater;
	}

	private static WebSettings web() {
		WebSettings web = new WebSettings();
		web.setAddress("0.0.0.0");

		return web;
	}
}
