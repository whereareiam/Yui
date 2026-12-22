package me.whereareiam.yui.installation.server;

import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.installation.api.DirectMessagePersistence;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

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

	@BeforeEach
	void setUp() {
		Guild guild = mock(Guild.class);
		when(jda.getGuildById(2)).thenReturn(guild);
	}

	@Test
	void aDirectMessageNobodyOpened_IsTheHosts() {
		StoredDirectMessages messages = new StoredDirectMessages(jda, stored);

		assertTrue(messages.belongs(CHANNEL, host));
		assertFalse(messages.belongs(CHANNEL, guest));
	}

	@Test
	void oneAServerOpened_IsItsAlone_AfterARestartToo() {
		new StoredDirectMessages(jda, stored).give(CHANNEL, guest);

		StoredDirectMessages restarted = new StoredDirectMessages(jda, stored);

		assertTrue(restarted.belongs(CHANNEL, guest));
		assertFalse(restarted.belongs(CHANNEL, host));
	}

	@Test
	void oneOfAServerYuiLeft_IsTheHostsAgain() {
		StoredDirectMessages messages = new StoredDirectMessages(jda, stored);
		messages.give(CHANNEL, guest);
		when(jda.getGuildById(2)).thenReturn(null);

		assertTrue(messages.belongs(CHANNEL, host));
	}

	private static Server server(long id, boolean host) {
		return Server.builder().id(id).name("s" + id).host(host).files(ConfigPath.of(Path.of("."))).data(Path.of(".")).build();
	}

	private static final class Stored implements DirectMessagePersistence {
		private final Map<Long, Long> servers = new HashMap<>();

		@Override
		public Map<Long, Long> load() {
			return Map.copyOf(servers);
		}

		@Override
		public void save(long channel, long server) {
			servers.put(channel, server);
		}
	}
}
