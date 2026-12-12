package me.whereareiam.yui.common.initialization;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.model.config.settings.Settings;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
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
	private final @NotNull ObjectProvider<Settings> settingsProvider;
	private final @NotNull Registry<LifecycleTask> lifecycleRegistry;
	private final @NotNull JDA jda;

	@PostConstruct
	public void registerSelf() {
		lifecycleRegistry.register(this);
	}

	@Override
	public String getName() {
		return "LEAVE_UNWANTED_GUILDS";
	}

	@Override
	public CompletableFuture<Void> start() {
		Settings settings = settingsProvider.getObject();
		String targetGuildId = settings.getGuild();

		jda.getGuilds()
				.stream()
				.filter(guild -> !guild.getId().equals(targetGuildId))
				.forEach(guild -> {
					log.info("Leaving guild '{}' ({})", guild.getName(), guild.getId());
					guild.leave().queue();
				});

		return CompletableFuture.completedFuture(null);
	}
}
