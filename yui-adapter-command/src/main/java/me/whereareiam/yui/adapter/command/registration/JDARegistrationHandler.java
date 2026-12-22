package me.whereareiam.yui.adapter.command.registration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.manager.YuiCommandManager;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import org.incendo.cloud.Command;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.discord.slash.DiscordSetting;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Command registration handler that integrates Cloud's root command deletion
 * with JDA slash command registration for Yui.
 * <p>
 * On registration, if JDA is ready and auto-registration is enabled, we
 * synchronize Discord slash commands with the current command tree.
 * This ensures commands appear in Discord even when they're registered
 * after JDA has already fired its Ready events.
 * <p>
 * On unregistration we simply re-synchronize the slash commands with the
 * current command tree after Cloud has marked a root command for deletion.
 */
@Slf4j
@RequiredArgsConstructor
public final class JDARegistrationHandler implements CommandRegistrationHandler<Interaction> {
	private static final Duration BATCH = Duration.ofMillis(100);

	private final @NotNull Scheduler scheduler;
	private final @NotNull YuiCommandManager commandManager;
	private final @NotNull HomeGuild home;

	private final AtomicBoolean syncScheduled = new AtomicBoolean(false);

	@Override
	public boolean registerCommand(@NotNull Command<Interaction> command) {
		if (!commandManager.discordSettings().get(DiscordSetting.AUTO_REGISTER_SLASH_COMMANDS) || !isConnected()) return true;

		if (!syncScheduled.compareAndSet(false, true)) return true;

		// Synchronizes after a short delay, so that commands registered together are sent at once; a failure is logged.
		scheduler.after("synchronize Discord slash commands", BATCH, () -> {
			syncScheduled.set(false);
			log.debug("Synchronizing Discord slash commands");
			synchronizeCommands();
		});

		return true;
	}

	@Override
	public void unregisterRootCommand(@NotNull CommandComponent<Interaction> rootCommand) {
		if (!commandManager.discordSettings().get(DiscordSetting.AUTO_REGISTER_SLASH_COMMANDS)) return;

		// If JDA is shutting down we can't talk to Discord; skip to avoid rejected requests
		if (!isConnected()) {
			log.debug("Skipping Discord command sync for '{}' because Discord is not connected", rootCommand.name());
			return;
		}

		log.debug("Re-synchronizing Discord slash commands after root command '{}' deletion", rootCommand.name());

		try {
			synchronizeCommands();
		} catch (RejectedExecutionException e) {
			log.debug("Skipping Discord re-sync for '{}' because JDA is shutting down", rootCommand.name());
		} catch (IllegalArgumentException | IllegalStateException e) {
			log.warn("Failed to re-register Discord commands after root command deletion", e);
		}
	}

	/**
	 * Sends the commands to the server. Discord's checks of a command throw {@link IllegalArgumentException} or
	 * {@link IllegalStateException}; a JDA that shuts down rejects the request with {@link RejectedExecutionException}.
	 */
	private void synchronizeCommands() {
		Guild guild = home.guild();
		if (guild != null) commandManager.registerGuildCommands(guild);
	}

	private boolean isConnected() {
		Guild guild = home.guild();

		return guild != null && guild.getJDA().getStatus() == JDA.Status.CONNECTED;
	}
}
