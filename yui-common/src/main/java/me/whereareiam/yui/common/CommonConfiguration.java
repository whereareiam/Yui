package me.whereareiam.yui.common;

import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.common.server.ServerClock;
import me.whereareiam.yui.installation.api.model.Server;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * The beans every part of a server's context shares, beside those the installation hands it, such as the connection to
 * Discord and the scheduler.
 */
@Configuration
public class CommonConfiguration {
	@Bean
	public @NotNull Clock clock(@NotNull ObjectProvider<Settings> settings) {
		return new ServerClock(settings);
	}

	/**
	 * @return where the server's configuration lies
	 */
	@Bean
	public @NotNull ConfigPath configPath(@NotNull Server server) {
		return server.getFiles();
	}
}
