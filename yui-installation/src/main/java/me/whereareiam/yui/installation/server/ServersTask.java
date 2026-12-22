package me.whereareiam.yui.installation.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.installation.api.StartupFinishedEvent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.events.guild.GuildJoinEvent;
import net.dv8tion.jda.api.events.guild.GuildLeaveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * The startup task that opens the spaces of the servers Yui is in, and from then on of each it is invited to, until it
 * leaves. Yui stops when not one of them can start.
 */
@Component
@RequiredArgsConstructor
public class ServersTask extends ListenerAdapter implements LifecycleTask {
	/**
	 * The task's name, for those that need the servers running.
	 */
	public static final String NAME = "SERVERS";

	private final @NotNull JDA jda;
	private final @NotNull RunningServers servers;
	private final @NotNull Scheduler scheduler;

	@Override
	public @NotNull String getName() {
		return NAME;
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		// Every command is a server's own, so there is none for all of Discord.
		jda.updateCommands().queue();
		jda.addEventListener(this);
		servers.settle();

		return CompletableFuture.completedFuture(null);
	}

	@Override
	public @NotNull CompletableFuture<Void> stop() {
		jda.removeEventListener(this);
		servers.closeAll();

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * @throws IllegalStateException when no server runs
	 */
	@EventListener
	public void onStartupFinished(@NotNull StartupFinishedEvent event) {
		if (servers.all().isEmpty())
			throw new IllegalStateException("Yui serves no server: it is in none that settings.yml admits, or none could start");
	}

	@Override
	public void onGuildJoin(@NotNull GuildJoinEvent event) {
		scheduler.run("open the space of a server", () -> servers.settle(event.getGuild()));
	}

	@Override
	public void onGuildLeave(@NotNull GuildLeaveEvent event) {
		scheduler.run("close the space of a server", () -> servers.close(event.getGuild().getIdLong()));
	}
}
