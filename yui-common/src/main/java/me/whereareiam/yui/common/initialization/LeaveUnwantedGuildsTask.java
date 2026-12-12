package me.whereareiam.yui.common.initialization;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * The startup task that has Yui leave every guild but the one its settings name, so a bot invited elsewhere serves
 * only its own server. It runs once the lifecycle starts, through {@link LifecycleTask}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LeaveUnwantedGuildsTask implements LifecycleTask {
	private final @NotNull HomeGuild home;
	private final @NotNull JDA jda;

	@Override
	public String getName() {
		return "LEAVE_UNWANTED_GUILDS";
	}

	@Override
	public CompletableFuture<Void> start() {
		jda.getGuilds()
				.stream()
				.filter(guild -> !home.is(guild))
				.forEach(guild -> {
					log.info("Leaving guild '{}' ({})", guild.getName(), guild.getId());
					guild.leave().queue();
				});

		return CompletableFuture.completedFuture(null);
	}
}
