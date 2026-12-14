package me.whereareiam.yui.common;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.common.scheduler.DefaultScheduler;
import me.whereareiam.yui.common.service.ServerClock;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.ChunkingFilter;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import net.dv8tion.jda.api.utils.cache.CacheFlag;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;

/**
 * The beans every part of Yui shares: the JDA connection to Discord, logged in with the token of
 * {@code settings.yml} and shut down with Yui, the clock, and the scheduler all timed and background work runs on.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class CommonConfiguration {
	private final @NotNull ObjectProvider<Settings> settingsProvider;
	private JDA jda;

	@Bean
	@Primary
	public JDA jda() {
		Settings settings = settingsProvider.getObject();

		try {
			if (settings.getGuild() == null) throw new IllegalStateException("Discord guild id is not set");
			if (settings.getToken() == null) throw new IllegalStateException("Discord token is not set");

			JDABuilder builder = JDABuilder
					.createDefault(settings.getToken())
					.setEnabledIntents(settings.getIntents())
					.setChunkingFilter(ChunkingFilter.ALL)
					.setMemberCachePolicy(MemberCachePolicy.ALL);
			// With presences, Yui knows who is online, such as for a member an agent calls for help.
			if (settings.getIntents().contains(GatewayIntent.GUILD_PRESENCES)) builder.enableCache(CacheFlag.ONLINE_STATUS);

			jda = builder.build().awaitReady();

		} catch (InterruptedException e) {
			throw new RuntimeException(e);
		}

		return jda;
	}

	@PreDestroy
	public void shutdownJda() {
		if (jda == null) return;

		log.info("Shutting down YUI");
		jda.shutdown();
	}

	@Bean
	public Clock clock() {
		return new ServerClock(settingsProvider);
	}

	@Bean(destroyMethod = "close")
	public DefaultScheduler scheduler(Clock clock) {
		return DefaultScheduler.start(clock);
	}
}
