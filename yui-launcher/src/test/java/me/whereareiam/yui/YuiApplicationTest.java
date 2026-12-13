package me.whereareiam.yui;

import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.persistence.PluginTables;
import me.whereareiam.yui.api.plugin.PluginBeans;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.common.config.provider.command.CommandFile;
import net.dv8tion.jda.api.JDA;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts Yui's whole context, every module of it and the plugins of this repository, on a new data folder, with
 * Discord stood in for: what fails only when the modules meet (a bean Spring cannot make, a cycle between them, a
 * configuration scanned into the wrong context, a plugin's class loader missing what Yui hands it) fails here instead
 * of on the first start against Discord.
 */
@SpringBootTest(classes = YuiApplication.class, properties = "attache.enabled=false")
class YuiApplicationTest {
	private static final List<Path> PLUGINS = Stream.of(System.getProperty("yui.test.plugins").split(File.pathSeparator))
			.map(Path::of)
			.toList();
	private static final Path DATA = data();

	@MockitoBean(answers = Answers.RETURNS_DEEP_STUBS)
	JDA jda;

	@Autowired
	ApplicationContext context;

	@Autowired
	PluginManager plugins;

	@Autowired
	Registry<Reloadable> reloadables;

	@Test
	void yuisContext_StartsWithEveryModule() {
		assertTrue(context.containsBean("commandManager"));
	}

	@Test
	void everyPluginOfThisRepository_Starts() {
		List<String> notEnabled = plugins.plugins().stream()
				.filter(plugin -> plugin.getState() != ExtensionState.ENABLED)
				.map(plugin -> plugin.getDescriptor().getId() + " " + plugin.getState())
				.toList();

		assertEquals(List.of(), notEnabled);
		assertEquals(PLUGINS.size(), plugins.plugins().size());
	}

	@Test
	void everyCommandsFile_IsReadByYui_AndReloadsBeforeWhatUsesIt() {
		List<Reloadable> all = List.copyOf(reloadables.getAll());
		Set<String> commandFiles = all.stream()
				.flatMap(reloadable -> reloadable instanceof CommandFile file ? Stream.of(file.id()) : Stream.empty())
				.collect(Collectors.toSet());

		assertEquals(Set.of(CommandTexts.CORE, "onboarding", "interests", "tickets", "rooms"), commandFiles);
		assertEquals(all.stream().sorted(Comparator.comparing(Reloadable::stage)).toList(), all);
	}

	@Test
	void yuisContext_HoldsNoneOfAPluginsConfigurations() {
		assertTrue(context.getBeansOfType(PluginTables.class).isEmpty());
		assertTrue(context.getBeansOfType(PluginBeans.class).isEmpty());
	}

	@AfterAll
	static void removeData() throws IOException {
		System.clearProperty("app.dir");
		try (Stream<Path> files = Files.walk(DATA)) {
			files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
		}
	}

	// Yui reads its folder from app.dir before the context exists, so the folder is made as the class loads.
	private static Path data() {
		try {
			Path data = Files.createTempDirectory("yui-context");
			Files.writeString(data.resolve("settings.yml"), "token: \"test\"\nguild: \"1\"\nlocale: \"en-US\"\n");
			Path plugins = Files.createDirectories(data.resolve("plugins"));
			for (Path plugin : PLUGINS) Files.copy(plugin, plugins.resolve(plugin.getFileName()));
			System.setProperty("app.dir", data.toString());

			return data;
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
