package me.whereareiam.yui.installation.server;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The spaces of the servers Yui serves. One that cannot start is logged and the others run on without it; the next
 * reload tries it again. Its changes are made one at a time, by {@link ServersTask} and {@link DefaultInstallation}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RunningServers {
	private final @NotNull JDA jda;
	private final @NotNull ServerAdmission admission;
	private final @NotNull ServerSpace.Opening opening;
	private final Map<Long, ServerSpace> running = new ConcurrentHashMap<>();

	/**
	 * @return the spaces that run now
	 */
	public @NotNull Collection<ServerSpace> all() {
		return List.copyOf(running.values());
	}

	/**
	 * Brings what runs in line with the settings and the guilds Yui is in, the host's own server first.
	 */
	synchronized void settle() {
		jda.getGuilds().stream()
				.sorted(Comparator.comparing(guild -> !admission.admitted(guild.getIdLong()).map(Server::isHost).orElse(false)))
				.forEach(this::settle);
	}

	/**
	 * Opens the space of a guild Yui serves, or leaves the guild when it does not serve it.
	 */
	synchronized void settle(@NotNull Guild guild) {
		Optional<Server> admitted = admission.admitted(guild.getIdLong());
		if (admitted.isEmpty()) {
			log.info("Leaving guild '{}' ({}), which settings.yml does not list", guild.getName(), guild.getId());
			close(guild.getIdLong());
			guild.leave().queue();
			return;
		}

		Server server = admitted.get();
		ServerSpace space = running.get(server.getId());
		if (space != null && space.server().getName().equals(server.getName())) return;

		close(server.getId());
		open(server, guild);
	}

	/**
	 * Closes the space of a guild, when it has one.
	 */
	synchronized void close(long guild) {
		ServerSpace space = running.remove(guild);
		if (space == null) return;

		space.close();
		log.info("[Servers] Closed {}", space.server().getName());
	}

	synchronized void closeAll() {
		List.copyOf(running.keySet()).forEach(this::close);
	}

	private void open(Server server, Guild guild) {
		try {
			running.put(server.getId(), opening.open(server));
			log.info("[Servers] Serving '{}' as {}", guild.getName(), server.getName());
		} catch (RuntimeException failure) {
			log.error("[Servers] '{}' ({}) cannot start; the others run on without it", guild.getName(), server.getName(), failure);
		}
	}
}
