package me.whereareiam.yui.adapter.plugin;

import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.micrometer.common.KeyValues;
import io.micrometer.observation.ObservationRegistry;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.testing.ExtensionJar;
import me.whereareiam.chassis.testing.LeakCheck;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.authority.RecordingChannelAccess;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.component.PlainLanguagePicker;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.deadline.Deadlines;
import me.whereareiam.yui.api.deadline.InMemoryDeadlines;
import me.whereareiam.yui.api.deadline.prompt.InMemoryPrompts;
import me.whereareiam.yui.api.deadline.prompt.Prompts;
import me.whereareiam.yui.api.panel.InMemoryPanelService;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.api.plugin.PluginRegistrations;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.installation.api.model.Server;
import org.apache.commons.logging.Log;
import org.example.greeting.Greeter;
import org.example.greeting.GreetingPlugin;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.GenericApplicationContext;

import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Yui's plugin runtime on a real Chassis host: a plugin jar with {@code @Plugin} starts in a Spring context of its own,
 * is attached to Yui while it starts, detached when it stops, and leaves no class loader behind. It sees Yui's API
 * and none of Yui's implementation.
 */
class PluginHostTest {
	@TempDir
	Path folder;

	private GenericApplicationContext yui;
	private final PluginLoads loads = new PluginLoads();
	private Recording registrations;
	private PluginHost host;

	@BeforeEach
	void setUp() throws Exception {
		ExtensionJar.of("yui-plugin.yml", """
				id: greeting
				version: 1.0.0
				main: org.example.greeting.GreetingPlugin
				updater:
				  release: { provider: GITHUB, id: example/greeting }
				""").with(GreetingPlugin.class, Greeter.class).write(folder.resolve("plugins/greeting.jar"));

		registrations = new Recording();
		yui = new GenericApplicationContext();
		yui.registerBean(PluginRegistrations.class, () -> registrations);
		yui.registerBean(ConfigPath.class, () -> ConfigPath.of(folder));
		yui.registerBean(InteractionService.class, IdleInteractionService::new);
		yui.registerBean(ChannelAccess.class, RecordingChannelAccess::new);
		yui.registerBean(LanguagePicker.class, () -> new PlainLanguagePicker(List.of()));
		yui.registerBean(Scheduler.class, () -> new ManualScheduler(Clock.systemUTC()));
		yui.registerBean(Deadlines.class, InMemoryDeadlines::new);
		yui.registerBean(Prompts.class, InMemoryPrompts::new);
		yui.registerBean(PanelService.class, InMemoryPanelService::new);
		yui.refresh();

		host = host(folder);
	}

	private PluginHost host(Path data) {
		Server server = Server.builder().id(1).name("test").files(ConfigPath.of(data)).data(data).build();

		return new PluginHost(yui, folder.resolve("plugins"), folder, server, loads);
	}

	@AfterEach
	void tearDown() {
		host.stop();
		yui.close();
	}

	@Test
	void twoServers_RunTheSamePlugin_EachOnItsOwn() throws Exception {
		PluginHost other = host(folder.resolve("servers/other"));
		host.start();
		other.start();

		other.disable("greeting");

		assertEquals(ExtensionState.ENABLED, host.find("greeting").orElseThrow().getState());
		assertEquals(ExtensionState.DISABLED, other.find("greeting").orElseThrow().getState());
		assertTrue(Files.exists(folder.resolve("servers/other/plugins.yml")));
		assertFalse(Files.exists(folder.resolve("plugins.yml")));
		other.stop();
	}

	@Test
	void aPlugin_StartsInItsOwnContextAndIsAttached() {
		host.start();

		assertEquals(ExtensionState.ENABLED, host.find("greeting").orElseThrow().getState());
		assertEquals(List.of("attach greeting"), registrations.events);
		assertNotSame(Greeter.class.getClassLoader(), registrations.loader, "The plugin's beans come from its own jar");
		assertTrue(host.updater("greeting").isPresent());
	}

	@Test
	void aDisabledPlugin_IsDetachedAndCollected() throws Exception {
		host.start();
		WeakReference<ClassLoader> loader = new WeakReference<>(registrations.loader);
		registrations.loader = null;

		host.disable("greeting");

		assertEquals(ExtensionState.DISABLED, host.find("greeting").orElseThrow().getState());
		assertEquals(List.of("attach greeting", "detach greeting"), registrations.events);
		assertTrue(LeakCheck.collected(loader, Duration.ofSeconds(10)), "The plugin's class loader is still reachable");
	}

	@Test
	void aPlugin_SeesYuisApiButNotItsImplementation() throws Exception {
		host.start();
		ClassLoader plugin = registrations.loader;

		assertEquals(YuiPlugin.class, plugin.loadClass(YuiPlugin.class.getName()));
		assertThrows(ClassNotFoundException.class, () -> plugin.loadClass(PluginHost.class.getName()));
	}

	@Test
	void aPlugin_ReadsJsonWithYuisJackson() throws Exception {
		host.start();
		ClassLoader plugin = registrations.loader;

		// A model's annotations and the mapper that reads them are one Jackson: Yui's.
		assertEquals(ObjectMapper.class, plugin.loadClass(ObjectMapper.class.getName()));
		assertEquals(JsonDeserializer.class, plugin.loadClass(JsonDeserializer.class.getName()));
		assertEquals(JsonDeserialize.class, plugin.loadClass(JsonDeserialize.class.getName()));
	}

	@Test
	void aPlugin_GetsTheLibrariesSpringsMethodsName() throws Exception {
		host.start();
		ClassLoader plugin = registrations.loader;

		// A part of Spring only the plugin loads, such as its web client, passes these to Yui's Spring.
		assertEquals(Log.class, plugin.loadClass(Log.class.getName()));
		assertEquals(ObservationRegistry.class, plugin.loadClass(ObservationRegistry.class.getName()));
		assertEquals(KeyValues.class, plugin.loadClass(KeyValues.class.getName()));
	}

	@Test
	void noExportedPackage_SplitsALibrary() throws IOException {
		List<String> split = new ArrayList<>();
		for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
			if (!entry.endsWith(".jar") || !Files.isRegularFile(Path.of(entry))) continue;

			Set<String> packages = packages(Path.of(entry));
			List<String> exported = packages.stream().filter(PluginHostTest::exported).toList();
			List<String> kept = packages.stream().filter(name -> !exported(name)).toList();
			if (!exported.isEmpty() && !kept.isEmpty())
				split.add(Path.of(entry).getFileName() + " exports " + exported.getFirst() + " but keeps " + kept);
		}

		assertEquals(List.of(), split, "A library is shared with plugins whole or not at all");
	}

	private static boolean exported(String name) {
		return PluginHost.EXPORTS.stream().anyMatch(export -> name.equals(export) || name.startsWith(export + "."));
	}

	// The packages of a jar's classes, leaving out its metadata, such as a multi-release jar's versions.
	private static Set<String> packages(Path jar) throws IOException {
		try (JarFile file = new JarFile(jar.toFile()); Stream<JarEntry> entries = file.stream()) {
			return entries.map(JarEntry::getName)
					.filter(name -> name.endsWith(".class") && name.contains("/") && !name.startsWith("META-INF/"))
					.map(name -> name.substring(0, name.lastIndexOf('/')).replace('/', '.'))
					.collect(TreeSet::new, Set::add, Set::addAll);
		}
	}

	// Records what Yui is told, as DefaultPluginRegistrations would act on it; a plugin names its beans by their class.
	private static final class Recording implements PluginRegistrations {
		private final List<String> events = new ArrayList<>();
		private ClassLoader loader;

		@Override
		public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
			String id = extension.descriptor().getId();
			events.add("attach " + id);
			loader = plugin.getBean(Greeter.class.getName()).getClass().getClassLoader();

			return () -> events.add("detach " + id);
		}
	}
}
