package me.whereareiam.yui;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.common.configuration.FileSystemConfigurationTypeResolver;
import me.whereareiam.yui.common.scheduler.DefaultScheduler;
import me.whereareiam.yui.common.service.lifecycle.LifecycleOrchestrator;
import me.whereareiam.yui.installation.api.model.config.InstallationSettings;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.ChunkingFilter;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import net.dv8tion.jda.api.utils.cache.CacheFlag;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.nio.file.Path;
import java.time.Clock;

/**
 * The beans every server of an installation shares: the connection to Discord, logged in with the token of
 * {@code settings.yml} and shut down with Yui, and the threads all timed and background work runs on. The installation
 * runs its own startup tasks as each server does.
 */
@Slf4j
@Configuration
@Import({FileSystemConfigurationTypeResolver.class, ConfiguraReader.class, LifecycleOrchestrator.class})
class InstallationConfiguration {
	/**
	 * @return the installation's files, those of every server
	 */
	@Bean
	public @NotNull ConfigPath configPath(@Qualifier("dataPath") @NotNull Path dataPath) {
		return ConfigPath.of(dataPath);
	}

	// The installation's own files name no role or channel, which only a server has.
	@Bean
	public @NotNull Configura configura(@NotNull FileSystemConfigurationTypeResolver resolver) {
		return ConfiguraConfiguration.build(resolver.getConfigurationType(), () -> {
			throw new IllegalStateException("A setting of the installation names something of a server");
		});
	}

	@Bean(destroyMethod = "shutdown")
	public @NotNull JDA jda(@NotNull InstallationSettings settings) throws InterruptedException {
		if (settings.getGuild() == null) throw new IllegalStateException("Discord guild id is not set");
		if (settings.getToken() == null) throw new IllegalStateException("Discord token is not set");

		JDABuilder builder = JDABuilder
				.createDefault(settings.getToken())
				.setEnabledIntents(settings.getIntents())
				.setChunkingFilter(ChunkingFilter.ALL)
				.setMemberCachePolicy(MemberCachePolicy.ALL);
		// With presences, Yui knows who is online, such as for a member an agent calls for help.
		if (settings.getIntents().contains(GatewayIntent.GUILD_PRESENCES)) builder.enableCache(CacheFlag.ONLINE_STATUS);

		return builder.build().awaitReady();
	}

	@Bean
	public @NotNull Clock clock() {
		return Clock.systemUTC();
	}

	@Bean(destroyMethod = "close")
	public @NotNull DefaultScheduler scheduler(@NotNull Clock clock) {
		return DefaultScheduler.start(clock);
	}
}
