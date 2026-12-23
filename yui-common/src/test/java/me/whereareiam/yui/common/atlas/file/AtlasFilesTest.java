package me.whereareiam.yui.common.atlas.file;

import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The files of {@code atlas/} as Yui reads them: names first, any folders, one id or several per kind.
 */
class AtlasFilesTest {
	@TempDir
	Path folder;

	private Configura configura;

	@BeforeEach
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	}

	@Test
	void namesOfEveryFile_AreReadWithTheirFile() throws IOException {
		write("community.yml", """
				verified:
				  role: "856952987896774696"
				""");
		write("software/products.yml", """
				socialismus:
				  role: "1206953855913300041"
				  category: "1389597327718875196"
				  channels: ["1368882378465873990", "1389597515124441168"]
				""");

		AtlasIndex index = read();

		assertEquals(Set.of("verified", "socialismus"), index.getEntries().keySet());
		AtlasIndex.Entry socialismus = index.get("socialismus").orElseThrow();
		assertEquals("software/products.yml", socialismus.getFile());
		assertEquals(Map.of(
				"role", Set.of(1206953855913300041L),
				"category", Set.of(1389597327718875196L),
				"channels", Set.of(1368882378465873990L, 1389597515124441168L)
		), socialismus.getIds());
	}

	@Test
	void noFolder_IsNoNames() {
		assertTrue(AtlasFiles.read(ConfigPath.of(folder.resolve("missing")), configura).getEntries().isEmpty());
	}

	@Test
	void aNameInTwoFiles_StopsYuiNamingBoth() throws IOException {
		write("a.yml", "staff:\n  role: \"1\"\n");
		write("b.yml", "staff:\n  role: \"2\"\n");

		IllegalStateException failure = assertThrows(IllegalStateException.class, this::read);
		assertTrue(failure.getMessage().contains("a.yml") && failure.getMessage().contains("b.yml"), failure.getMessage());
	}

	@Test
	void aValueThatIsNoId_StopsYuiNamingTheFile() throws IOException {
		write("staff.yml", "staff:\n  role: STAFF\n");

		IllegalStateException failure = assertThrows(IllegalStateException.class, this::read);
		assertTrue(failure.getMessage().contains("staff.yml: staff.role"), failure.getMessage());
	}

	@Test
	void aNameThatIsNoKey_StopsYui() throws IOException {
		write("staff.yml", "Staff:\n  role: \"1\"\n");

		assertThrows(IllegalStateException.class, this::read);
	}

	private AtlasIndex read() {
		return AtlasFiles.read(ConfigPath.of(folder), configura);
	}

	private void write(String name, String content) throws IOException {
		Path file = folder.resolve(name);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}
}
