package me.whereareiam.yui.installation.server;

import me.whereareiam.yui.installation.api.DirectMessagePersistence;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Which server each direct message belongs to, and which sent each note, kept in the database. One whose server Yui is
 * no longer in is the host's own again. Notes are forgotten after {@link #KEPT}, looked at once a day.
 */
@Component
public class StoredDirectMessages implements DirectMessages {
	/**
	 * How long a note is kept.
	 */
	static final Duration KEPT = Duration.ofDays(90);

	private final @NotNull JDA jda;
	private final @NotNull DirectMessagePersistence persistence;
	private final @NotNull Clock clock;
	private final Map<Long, Long> servers;
	private final AtomicReference<Instant> cleaned = new AtomicReference<>(Instant.EPOCH);

	public StoredDirectMessages(@NotNull JDA jda, @NotNull DirectMessagePersistence persistence, @NotNull Clock clock) {
		this.jda = jda;
		this.persistence = persistence;
		this.clock = clock;
		this.servers = new ConcurrentHashMap<>(persistence.load());
	}

	@Override
	public void give(long channel, @NotNull Server server) {
		Long before = servers.put(channel, server.getId());
		if (before == null || before != server.getId()) persistence.save(channel, server.getId());
	}

	@Override
	public boolean belongs(long channel, @NotNull Server server) {
		return owns(servers.get(channel), server);
	}

	@Override
	public void giveNote(long message, @NotNull Server server) {
		Instant now = clock.instant();
		persistence.saveNote(message, server.getId(), now);

		Instant last = cleaned.get();
		if (last.plus(Duration.ofDays(1)).isBefore(now) && cleaned.compareAndSet(last, now)) persistence.forgetNotes(now.minus(KEPT));
	}

	@Override
	public boolean belongs(long channel, long message, @NotNull Server server) {
		return persistence.note(message).map(owner -> owns(owner, server)).orElseGet(() -> belongs(channel, server));
	}

	private boolean owns(@Nullable Long owner, Server server) {
		if (owner == null || jda.getGuildById(owner) == null) return server.isHost();

		return owner == server.getId();
	}
}
