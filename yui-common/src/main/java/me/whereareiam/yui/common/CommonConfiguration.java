package me.whereareiam.yui.common;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.config.settings.Settings;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.utils.ChunkingFilter;
import net.dv8tion.jda.api.utils.MemberCachePolicy;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.time.Clock;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

/**
 * The beans every part of Yui shares: the JDA connection to Discord, logged in with the token of
 * {@code settings.yml} and shut down with Yui, the clock, and the schedulers for timed work and journeys' timeouts.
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
		return Clock.systemUTC();
	}

	@Bean(destroyMethod = "shutdown")
	public ScheduledExecutorService scheduledPool() {
		return Executors.newScheduledThreadPool(
				Math.max(2, Runtime.getRuntime().availableProcessors()),
				Thread.ofVirtual().name("yui-scheduled", 0).factory()
		);
	}

	@Bean
	public ThreadPoolTaskScheduler journeyTimeoutScheduler() {
		ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
		scheduler.setPoolSize(1);
		scheduler.setThreadNamePrefix("yui-journey-timeout-");
		scheduler.setRemoveOnCancelPolicy(true);
		scheduler.initialize();

		return scheduler;
	}
}
