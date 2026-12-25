package me.whereareiam.yui;

import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.adapter.command.executor.UpdateCheckCommand;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.persistence.PluginTables;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.plugin.PluginBeans;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.common.command.config.CommandFile;
import me.whereareiam.yui.common.service.lifecycle.ReloadableRegistry;
import me.whereareiam.yui.installation.api.Installation;
import me.whereareiam.yui.installation.server.RunningServers;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Starts all of Yui on a new data folder, every module of it and the plugins of this repository, in two servers, with
 * Discord stood in for: what fails only when the modules meet (a bean Spring cannot make, a cycle between them, a
 * configuration scanned into the wrong context, a plugin's class loader missing what Yui hands it) fails here instead
 * of on the first start against Discord.
 */
@SpringBootTest(classes = YuiApplication.class, properties = "attache.enabled=false")
class YuiApplicationTest {
	private static final long HOST = 1;
	private static final long GUEST = 2;
	private static final List<Path> PLUGINS = Stream.of(System.getProperty("yui.test.plugins").split(File.pathSeparator))
			.map(Path::of)
			.toList();
	private static final Path DATA = data();

	@TestBean
	JDA jda;

	@Autowired
	RunningServers servers;

	@Autowired
	Installation installation;

	@Autowired
	ApplicationContext context;

	@Test
	void eachServer_StartsWithEveryModule_InAContextOfItsOwn() {
		assertEquals(2, servers.all().size());
		assertNotSame(server(HOST), server(GUEST));
		assertTrue(server(HOST).containsBean("commandManager"));
		assertTrue(server(GUEST).containsBean("commandManager"));
		assertFalse(context.containsBean("commandManager"));
	}

	@Test
	void everyPluginOfThisRepository_StartsInBothServers_ButWhereItIsOff() {
		assertEquals(Map.of(ExtensionState.ENABLED, (long) PLUGINS.size()), states(HOST));
		assertEquals(ExtensionState.DISABLED, server(GUEST).getBean(PluginManager.class).find("rooms").orElseThrow().getState());
		assertEquals(Map.of(ExtensionState.ENABLED, PLUGINS.size() - 1L, ExtensionState.DISABLED, 1L), states(GUEST));
	}

	@Test
	void aServersOwnFile_IsLaidOverTheSharedOne() {
		assertEquals(DiscordLocale.ENGLISH_US, server(HOST).getBean(Settings.class).getLocale());
		assertEquals(DiscordLocale.RUSSIAN, server(GUEST).getBean(Settings.class).getLocale());
		assertEquals(ZoneId.of("Europe/Amsterdam"), server(GUEST).getBean(Settings.class).getTimeZone());
	}

	@Test
	void whatAServerStores_IsItsOwn() {
		Subject member = Subject.member(7);
		server(HOST).getBean(LimitPersistence.class).save("test", member, new LimitPersistence.Window(Instant.now().plusSeconds(60), 1));

		assertTrue(server(HOST).getBean(LimitPersistence.class).find("test", member).isPresent());
		assertTrue(server(GUEST).getBean(LimitPersistence.class).find("test", member).isEmpty());
	}

	// What follows a changed language, such as the member's roles, runs before the installation's transaction let its connection
	// go, and reads what the server stores.
	@Test
	void whatAServerStores_IsReadWhileATransactionOfTheInstallationRuns() {
		for (long id : List.of(HOST, GUEST)) {
			ApplicationContext server = server(id);
			PlatformTransactionManager installation = server.getBean(Installation.TRANSACTIONS, PlatformTransactionManager.class);

			Map<String, Long> roles = new TransactionTemplate(installation)
					.execute(status -> server.getBean(AuthorityPersistence.class).madeRoles());

			assertEquals(Map.of(), roles);
		}
	}

	@Test
	void theLanguagesAPersonSpeaks_FollowThemToTheOtherServer() {
		User person = mock(User.class);
		when(person.getIdLong()).thenReturn(77L);
		FluctlightService there = server(GUEST).getBean(FluctlightService.class);
		FluctlightService here = server(HOST).getBean(FluctlightService.class);
		assertEquals(DiscordLocale.RUSSIAN, there.get(person).getPrimaryLanguage());
		assertEquals(DiscordLocale.ENGLISH_US, here.get(person).getPrimaryLanguage());

		here.changePrimaryLanguage(here.get(person), DiscordLocale.ENGLISH_US);
		assertEquals(DiscordLocale.ENGLISH_US, there.get(person).getPrimaryLanguage());

		there.clear(there.get(person));
		assertEquals(DiscordLocale.ENGLISH_US, there.get(person).getPrimaryLanguage());
	}

	@Test
	void onlyTheHostsOwnServer_LooksAfterTheInstallation() {
		assertEquals(1, server(HOST).getBeansOfType(UpdateCheckCommand.class).size());
		assertEquals(0, server(GUEST).getBeansOfType(UpdateCheckCommand.class).size());
	}

	@Test
	void everyCommandsFile_IsReadByYui_AndReloadsBeforeWhatUsesIt() {
		List<Reloadable> all = List.copyOf(server(HOST).getBean(ReloadableRegistry.class).getAll());
		Set<String> commandFiles = all.stream()
				.flatMap(reloadable -> reloadable instanceof CommandFile file ? Stream.of(file.id()) : Stream.empty())
				.collect(Collectors.toSet());

		assertEquals(Set.of(CommandTexts.CORE, "onboarding", "interests", "tickets", "rooms"), commandFiles);
		assertEquals(all.stream().sorted(Comparator.comparing(Reloadable::stage)).toList(), all);
	}

	@Test
	void aServersContext_HoldsNoneOfAPluginsConfigurations() {
		assertTrue(server(HOST).getBeansOfType(PluginTables.class).isEmpty());
		assertTrue(server(HOST).getBeansOfType(PluginBeans.class).isEmpty());
	}

	@AfterAll
	static void removeData() throws IOException {
		System.clearProperty("app.dir");
		try (Stream<Path> files = Files.walk(DATA)) {
			files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
		}
	}

	private ApplicationContext server(long id) {
		return servers.all().stream()
				.filter(space -> space.server().getId() == id)
				.map(space -> ((ServerContext) space).getContext())
				.findFirst()
				.orElseThrow();
	}

	private Map<ExtensionState, Long> states(long server) {
		return server(server).getBean(PluginManager.class).plugins().stream()
				.collect(Collectors.groupingBy(InstalledExtension::getState, Collectors.counting()));
	}

	// Discord with the two servers in it, there as Yui starts.
	static JDA jda() {
		JDA jda = mock(JDA.class, Answers.RETURNS_DEEP_STUBS);
		List<Guild> guilds = List.of(guild(GUEST), guild(HOST));
		when(jda.getGuilds()).thenReturn(guilds);
		for (Guild guild : guilds) when(jda.getGuildById(guild.getIdLong())).thenReturn(guild);

		return jda;
	}

	private static Guild guild(long id) {
		Guild guild = mock(Guild.class, Answers.RETURNS_DEEP_STUBS);
		when(guild.getIdLong()).thenReturn(id);
		when(guild.getId()).thenReturn(String.valueOf(id));

		return guild;
	}

	// Yui reads its folder from app.dir before the context exists, so the folder is made as the class loads.
	private static Path data() {
		try {
			Path data = Files.createTempDirectory("yui-context");
			Files.writeString(data.resolve("settings.yml"), """
					token: "test"
					guild: "1"
					servers:
					  guest: "2"
					locale: "en-US"
					time-zone: "Europe/Amsterdam"
					""");
			Path guest = Files.createDirectories(data.resolve("servers/guest"));
			Files.writeString(guest.resolve("settings.yml"), "locale: ru\n");
			Files.writeString(guest.resolve("plugins.yml"), "disabled: [rooms]\n");
			Path plugins = Files.createDirectories(data.resolve("plugins"));
			for (Path plugin : PLUGINS) Files.copy(plugin, plugins.resolve(plugin.getFileName()));
			System.setProperty("app.dir", data.toString());

			return data;
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
