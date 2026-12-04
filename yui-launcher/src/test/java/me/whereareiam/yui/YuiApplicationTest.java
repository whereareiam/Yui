package me.whereareiam.yui;

import me.whereareiam.yui.api.persistence.PluginTables;
import me.whereareiam.yui.api.plugin.PluginBeans;
import net.dv8tion.jda.api.JDA;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Starts Yui's whole context, every module of it, on a new data folder, with Discord stood in for: what fails only
 * when the modules meet (a bean Spring cannot make, a cycle between them, a configuration scanned into the wrong
 * context) fails here instead of on the first start against Discord.
 */
@SpringBootTest(classes = YuiApplication.class, properties = "attache.enabled=false")
class YuiApplicationTest {
	private static final Path DATA = data();

	@MockitoBean(answers = Answers.RETURNS_DEEP_STUBS)
	JDA jda;

	@Autowired
	ApplicationContext context;

	@Test
	void yuisContext_StartsWithEveryModule() {
		assertTrue(context.containsBean("commandManager"));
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
			System.setProperty("app.dir", data.toString());

			return data;
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}
}
