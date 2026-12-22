package me.whereareiam.yui.installation.server;

import me.whereareiam.yui.installation.api.DirectMessagePersistence;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which server each direct message belongs to, kept in the database. One whose server Yui is no longer in is the
 * host's own again.
 */
@Component
public class StoredDirectMessages implements DirectMessages {
	private final @NotNull JDA jda;
	private final @NotNull DirectMessagePersistence persistence;
	private final Map<Long, Long> servers;

	public StoredDirectMessages(@NotNull JDA jda, @NotNull DirectMessagePersistence persistence) {
		this.jda = jda;
		this.persistence = persistence;
		this.servers = new ConcurrentHashMap<>(persistence.load());
	}

	@Override
	public void give(long channel, @NotNull Server server) {
		Long before = servers.put(channel, server.getId());
		if (before == null || before != server.getId()) persistence.save(channel, server.getId());
	}

	@Override
	public boolean belongs(long channel, @NotNull Server server) {
		Long owner = servers.get(channel);
		if (owner == null || jda.getGuildById(owner) == null) return server.isHost();

		return owner == server.getId();
	}
}
