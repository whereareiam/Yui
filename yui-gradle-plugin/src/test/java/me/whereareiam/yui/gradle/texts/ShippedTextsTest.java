package me.whereareiam.yui.gradle.texts;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
				"de greeting.commands.hello.reply: Never shows {mention}, which the default locale always shows",
				"de greeting.commands.hello.reply: Uses {name}, which the default locale does not",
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

	@Test
	void aRussianPlural_WithoutFewOrMany_IsNamed() throws IOException {
		write("en-US/greeting/commands.json", "{\"waiting\": \"{count, plural, one {# member waits} other {# members wait}}\"}");
		write("ru/greeting/commands.yml", "waiting: \"{count, plural, one {# участник ждёт} other {# участника ждут}}\"\n");
		write("de/greeting/commands.yml", "waiting: \"{count, plural, one {# Mitglied wartet} other {# Mitglieder warten}}\"\n");

		assertEquals(List.of(
				"ru greeting.commands.waiting: The plural 'count' lacks few, many"
		), mismatches());
	}

	@Test
	void aRussianPlural_WithEveryForm_Matches() throws IOException {
		write("en-US/greeting/commands.json", "{\"waiting\": \"{count, plural, one {# member} other {# members}}\"}");
		write("ru/greeting/commands.yml", "waiting: \"{count, plural, one {# участник} few {# участника} many {# участников} other {# участника}}\"\n");

		assertEquals(List.of(), mismatches());
	}

	@Test
	void theValuesOfBranches_AreComparedAndQuotedOnesAreText() throws IOException {
		write("en-US/greeting/commands.json", "{\"entry\": \"{kind, select, MEMBER {A member} other {{kind}}} by {name}\"}");
		write("de/greeting/commands.yml", "entry: \"{kind, select, MEMBER {Mitglied {who}} other {{kind}}} von '{this}' {name}\"\n");

		assertEquals(List.of(
				"de greeting.commands.entry: Uses {who}, which the default locale does not"
		), mismatches());
	}

	@Test
	void aValueTheDefaultShowsInOneBranchOnly_MayBeLeftOut() throws IOException {
		write("en-US/greeting/commands.json", "{\"entry\": \"{name}{kind, select, MEMBER { by {who}} other {}}\"}");
		write("de/greeting/commands.yml", "entry: \"{name}{kind, select, MEMBER { (Mitglied)} other {}}\"\n");

		assertEquals(List.of(), mismatches());
	}

	@Test
	void aTextThatIsNoValidMessage_IsNamed() throws IOException {
		write("en-US/greeting/commands.json", "{\"hello\": \"Hello {name}\"}");
		write("de/greeting/commands.yml", "hello: \"Hallo {name\"\n");

		List<String> mismatches = mismatches();

		assertEquals(1, mismatches.size(), () -> "Mismatches: " + mismatches);
		assertTrue(mismatches.getFirst().startsWith("de greeting.commands.hello: is no valid message: "), mismatches.getFirst());
	}

	@Test
	void aLocaleInOneFile_IsReadByItsWholeKeys() throws IOException {
		write("en-US/greeting/commands.json", "{\"hello\": {\"reply\": \"Hello {mention}\", \"bye\": \"Bye\"}}");
		write("de.yml", "greeting:\n  commands:\n    hello:\n      reply: \"Hallo {mention}\"\n");

		assertEquals(List.of("de greeting.commands.hello.bye: missing"), mismatches());
	}

	@Test
	void aFileThatCannotBeRead_IsNamed() throws IOException {
		write("en-US/greeting/commands.json", "{\"hello\": \"Hello\"}");
		write("de/greeting/commands.yml", "hello: 5\n");

		assertEquals(List.of("de/greeting/commands.yml: A message is text; write it in quotes"), mismatches());
	}

	private List<String> mismatches() {
		return ShippedTexts.mismatches(folder.resolve("defaults"), folder.resolve("shipped"), Map.of("(.+\\.)?commands\\.[^.]+\\.description", 20));
	}

	private void write(String path, String content) throws IOException {
		Path file = path.startsWith("en-US/") ? folder.resolve("defaults").resolve(path) : folder.resolve("shipped").resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}
}
