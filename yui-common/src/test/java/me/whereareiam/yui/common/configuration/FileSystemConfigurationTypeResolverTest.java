package me.whereareiam.yui.common.configuration;

import me.whereareiam.yui.api.type.ConfigurationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileSystemConfigurationTypeResolverTest {
	@TempDir
	Path folder;

	@Test
	void aNewFolder_IsYamlAndIsLeftAsItIs() throws IOException {
		assertEquals(ConfigurationType.YAML, resolve());
		try (var files = Files.list(folder)) {
			assertEquals(0, files.count());
		}
	}

	@Test
	void settingsInJson_MakeEveryFileJson() throws IOException {
		Files.writeString(folder.resolve("settings.json"), "{}");

		assertEquals(ConfigurationType.JSON, resolve());
	}

	@Test
	void settingsInBothFormats_AreRefused() throws IOException {
		Files.writeString(folder.resolve("settings.json"), "{}");
		Files.writeString(folder.resolve("settings.yml"), "");

		assertThrows(IllegalStateException.class, this::resolve);
	}

	private ConfigurationType resolve() {
		return new FileSystemConfigurationTypeResolver(folder).getConfigurationType();
	}
}
