package me.whereareiam.yui.example.model;

import me.whereareiam.configura.Configura;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reads {@code settings.yml} with Configura, the library Yui reads a plugin's files with: the file fills the final
 * fields through the constructor, and what it leaves out takes the defaults.
 */
class GreetingSettingsTest {
	@TempDir
	Path folder;

	private final Configura configura = Configura.builder().build();

	@Test
	void theFile_SetsTheEmoji() throws IOException {
		Files.writeString(folder.resolve("settings.yml"), "emoji: \"🌸\"\n");

		GreetingSettings settings = configura.merge(folder.resolve("settings.yml"), new GreetingSettings());

		assertEquals("🌸", settings.getEmoji());
	}

	@Test
	void withoutAFile_TheEmojiIsAWave() {
		GreetingSettings settings = configura.merge(folder.resolve("settings.yml"), new GreetingSettings());

		assertEquals("👋", settings.getEmoji());
	}
}
