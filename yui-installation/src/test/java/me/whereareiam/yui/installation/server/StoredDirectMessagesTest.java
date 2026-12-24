package me.whereareiam.yui.installation.server;

import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.installation.api.DirectMessagePersistence;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.threeten.extra.MutableClock;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StoredDirectMessagesTest {
	private static final long CHANNEL = 7;

	private final Server host = server(1, true);
	private final Server guest = server(2, false);
	private final JDA jda = mock(JDA.class);
	private final Stored stored = new Stored();
	private final MutableClock clock = MutableClock.of(Instant.parse("2026-12-22T12:00:00Z"), ZoneOffset.UTC);

	@BeforeEach
	void setUp() {
		Guild guild = mock(Guild.class);
		when(jda.getGuildById(2)).thenReturn(guild);
	}

	@Test
	void aDirectMessageNobodyOpened_IsTheHosts() {
		StoredDirectMessages messages = new StoredDirectMessages(jda, stored, clock);

		assertTrue(messages.belongs(CHANNEL, host));
		assertFalse(messages.belongs(CHANNEL, guest));
	}

	@Test
	void oneAServerOpened_IsItsAlone_AfterARestartToo() {
		new StoredDirectMessages(jda, stored, clock).give(CHANNEL, guest);

		StoredDirectMessages restarted = new StoredDirectMessages(jda, stored, clock);

		assertTrue(restarted.belongs(CHANNEL, guest));
		assertFalse(restarted.belongs(CHANNEL, host));
	}

	@Test
	void oneOfAServerYuiLeft_IsTheHostsAgain() {
		StoredDirectMessages messages = new StoredDirectMessages(jda, stored, clock);
		messages.give(CHANNEL, guest);
		when(jda.getGuildById(2)).thenReturn(null);

		assertTrue(messages.belongs(CHANNEL, host));
	}

	@Test
	void aNote_IsTheServersThatSentIt_WhoeverTheDirectMessageBelongsTo() {
		new StoredDirectMessages(jda, stored, clock).giveNote(9, guest);

		StoredDirectMessages restarted = new StoredDirectMessages(jda, stored, clock);

		assertTrue(restarted.belongs(CHANNEL, host));
		assertTrue(restarted.belongs(CHANNEL, 9, guest));
		assertFalse(restarted.belongs(CHANNEL, 9, host));
		assertTrue(restarted.belongs(CHANNEL, 10, host));
	}

	@Test
	void anOldNote_IsForgotten() {
		StoredDirectMessages messages = new StoredDirectMessages(jda, stored, clock);
		messages.giveNote(9, guest);
		clock.add(StoredDirectMessages.KEPT.plusDays(1));

		messages.giveNote(10, guest);

		assertEquals(Set.of(10L), stored.notes.keySet());
	}

	private static Server server(long id, boolean host) {
		return Server.builder().id(id).name("s" + id).host(host).files(ConfigPath.of(Path.of("."))).data(Path.of(".")).build();
	}

	private static final class Stored implements DirectMessagePersistence {
		private final Map<Long, Long> servers = new HashMap<>();
		private final Map<Long, Long> notes = new HashMap<>();
		private final Map<Long, Instant> sent = new HashMap<>();

		@Override
		public Map<Long, Long> load() {
			return Map.copyOf(servers);
		}

		@Override
		public void save(long channel, long server) {
			servers.put(channel, server);
		}

		@Override
		public Optional<Long> note(long message) {
			return Optional.ofNullable(notes.get(message));
		}

		@Override
		public void saveNote(long message, long server, Instant sentAt) {
			notes.put(message, server);
			sent.put(message, sentAt);
		}

		@Override
		public void forgetNotes(Instant before) {
			notes.keySet().removeIf(message -> sent.get(message).isBefore(before));
		}
	}
}
