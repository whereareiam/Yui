package me.whereareiam.yui.gradle.texts;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShippedTextsTest {
	@TempDir
	Path folder;

	@Test
	void aLocaleWithEveryTextAndNoOther_Matches() throws IOException {
		write("en-US/greeting/commands.json", "{\"hello\": {\"reply\": \"Hello {mention}\", \"lines\": [\"a\", \"b\"]}}");
		write("ru/greeting/commands.yml", "hello:\n  reply: \"Привет, {mention}\"\n  lines:\n    - \"а\"\n    - \"б\"\n");

		assertEquals(List.of(), mismatches());
	}

	@Test
	void aMissingText_AStrayOneAndAnUnknownValue_AreEachNamed() throws IOException {
		write("en-US/greeting/commands.json", "{\"hello\": {\"reply\": \"Hello {mention}\", \"bye\": \"Bye\"}}");
		write("de/greeting/commands.yml", "hello:\n  reply: \"Hallo {name}\"\n  wave: \"Winken\"\n");

		assertEquals(List.of(
				"de greeting.commands.hello.bye: missing",
				"de greeting.commands.hello.reply: inserts {name}, which its default does not",
				"de greeting.commands.hello.wave: no such text is declared"
		), mismatches());
	}

	@Test
	void aCommandsDescription_LongerThanItsLimit_IsNamedInEveryLocale() throws IOException {
		write("en-US/greeting/commands.json", "{\"hello\": {\"description\": \"Says hello to a member\"}}");
		write("de/greeting/commands.yml", "hello:\n  description: \"Begrüßt ein Mitglied\"\n");

		assertEquals(List.of(
				"en-US greeting.commands.hello.description: is 22 characters long, at most 20 fit"
		), mismatches());
	}

	private List<String> mismatches() {
		return ShippedTexts.mismatches(folder.resolve("defaults/en-US"), folder.resolve("shipped"), Map.of("(.+\\.)?commands\\.[^.]+\\.description", 20));
	}

	private void write(String path, String content) throws IOException {
		Path file = path.startsWith("en-US/") ? folder.resolve("defaults").resolve(path) : folder.resolve("shipped").resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}
}
