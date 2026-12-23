package me.whereareiam.yui.installation.config;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.update.type.UpdateCheck;
import me.whereareiam.yui.api.update.type.UpdateWarning;
import me.whereareiam.yui.installation.api.model.config.InstallationSettings;
import me.whereareiam.yui.installation.api.model.config.UpdaterSettings;
import me.whereareiam.yui.installation.api.model.config.WebSettings;
import me.whereareiam.yui.installation.api.type.Admission;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * The values a setting of the installation takes when {@code settings.yml} does not name it. The token and the guild
 * have none: Yui does not start until the file names them.
 */
@Component
public class InstallationSettingsTemplate implements DefaultsProvider<InstallationSettings> {
	@Override
	public InstallationSettings supply(InstallationSettings settings) {
		settings.setIntents(List.of(
				GatewayIntent.GUILD_MESSAGES,
				GatewayIntent.MESSAGE_CONTENT,
				GatewayIntent.GUILD_MEMBERS,
				GatewayIntent.GUILD_PRESENCES,
				GatewayIntent.GUILD_VOICE_STATES,
				GatewayIntent.GUILD_EXPRESSIONS,
				GatewayIntent.SCHEDULED_EVENTS
		));
		settings.setAdmit(Admission.EVERYONE);
		settings.setServers(Map.of());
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
