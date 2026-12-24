package me.whereareiam.yui.installation.server;

import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.web.WebhookHandler;
import me.whereareiam.yui.api.web.WebhookHandlers;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.installation.api.model.Server;
import me.whereareiam.yui.installation.config.InstallationSettingsProvider;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Answers;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Which servers' spaces run, with spaces that only write down what happens to them.
 */
class RunningServersTest {
	private static final long HOST = 1;

	private final JDA jda = mock(JDA.class);
	@TempDir
	private Path data;
	private final Set<String> broken = new HashSet<>();
	private final List<String> happened = new ArrayList<>();
	private RunningServers servers;
	private DefaultInstallation installation;

	@BeforeEach
	void setUp() {
		InstallationSettingsProvider settings = names("second", "third");
		servers = new RunningServers(jda, new ServerAdmission(settings, data), Space::new);
		installation = new DefaultInstallation(settings, servers);
	}

	// Guild 1 is the host's, 2 and 3 are listed under these names; no other is admitted.
	private InstallationSettingsProvider names(String second, String third) {
		return new SettingsFile(data).write("""
				guild: "1"
				admit: listed
				servers:
				  host: "1"
				  %s: "2"
				  %s: "3"
				""".formatted(second, third));
	}

	@Test
	void everyAdmittedServer_Runs_TheHostsOwnFirst() {
		in(guild(2), guild(HOST));

		servers.settle();

		assertEquals(List.of("open host", "open second"), happened);
	}

	@Test
	void aServerNotAdmitted_IsLeft() {
		Guild stranger = guild(9);
		in(guild(HOST), stranger);

		servers.settle();

		verify(stranger).leave();
		assertEquals(List.of("open host"), happened);
	}

	@Test
	void aServerThatCannotStart_LeavesTheOthersRunning_AndIsTriedAgainOnAReload() {
		Guild second = guild(2);
		in(guild(HOST), second, guild(3));
		broken.add("second");
		servers.settle();
		assertEquals(List.of("open host", "open third"), happened);
		verify(second, never()).leave();

		broken.clear();
		happened.clear();
		installation.reload();

		assertEquals(List.of("reload third", "open second"), happened);
	}

	@Test
	void aServerRenamed_IsOpenedAgain_WithTheFilesOfItsNewName() {
		in(guild(HOST), guild(2));
		servers.settle();
		happened.clear();
		names("renamed", "third");

		installation.reload();

		assertEquals(List.of("reload second", "close second", "open renamed"), happened);
	}

	@Test
	void languagesChangedInAServer_AreToldToTheOthers() {
		in(guild(HOST), guild(2), guild(3));
		servers.settle();
		happened.clear();

		installation.languagesChanged(7, server(2, "second"));

		assertEquals(Set.of("languages host", "languages third"), Set.copyOf(happened));
	}

	@Test
	void aWebhook_ReachesTheReceiverOfTheServerItNames() {
		in(guild(HOST), guild(2));
		servers.settle();
		ServerWebhooks webhooks = new ServerWebhooks(servers);

		WebhookHandler receiver = webhooks.find("second/feeds-github").orElseThrow();

		assertSame(((Space) space("second")).receiver, receiver);
		assertTrue(webhooks.find("feeds-github").isEmpty());
		assertTrue(webhooks.find("elsewhere/feeds-github").isEmpty());
	}

	private ServerSpace space(String name) {
		return servers.all().stream().filter(space -> space.server().getName().equals(name)).findFirst().orElseThrow();
	}

	private void in(Guild... guilds) {
		when(jda.getGuilds()).thenReturn(List.of(guilds));
	}

	private static Guild guild(long id) {
		Guild guild = mock(Guild.class, Answers.RETURNS_DEEP_STUBS);
		when(guild.getIdLong()).thenReturn(id);

		return guild;
	}

	private static Server server(long id, String name) {
		return Server.builder().id(id).name(name).host(id == HOST).files(ConfigPath.of(Path.of("."))).data(Path.of(".")).build();
	}

	private final class Space implements ServerSpace {
		private final Server server;
		private final WebhookReceiver receiver = request -> {
		};

		private Space(Server server) {
			if (broken.contains(server.getName())) throw new IllegalStateException("broken");

			this.server = server;
			happened.add("open " + server.getName());
		}

		@Override
		public Server server() {
			return server;
		}

		@Override
		public WebhookHandlers webhooks() {
			return path -> path.equals("feeds-github") ? Optional.of(receiver) : Optional.empty();
		}

		@Override
		public void reload() {
			happened.add("reload " + server.getName());
		}

		@Override
		public void languagesChanged(long person) {
			happened.add("languages " + server.getName());
		}

		@Override
		public void close() {
			happened.add("close " + server.getName());
		}
	}
}
