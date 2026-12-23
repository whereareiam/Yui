package me.whereareiam.yui.common.configuration;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigReader.Uniqueness;
import me.whereareiam.yui.api.type.ConfigurationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads folders of files and ids the way plugins' providers read them.
 */
class ConfiguraReaderTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));

	@Test
	void aFolder_GivesEachFilesEntriesByItsPath() throws IOException {
		write("posts/server.yml", "rules:\n  title: Rules\n");
		write("posts/events/winter.yml", "advent:\n  title: Advent\n");

		Map<String, Map<String, Entry>> files = reader.readFolder(place("posts"), Entry.class, Uniqueness.ACROSS_FILES);

		assertEquals(List.of("events/winter", "server"), List.copyOf(files.keySet()));
		assertEquals("Advent", files.get("events/winter").get("advent").title);
	}

	@Test
	void aMissingFolder_HasNoFiles() {
		assertTrue(reader.readFolder(place("posts"), Entry.class, Uniqueness.PER_FILE).isEmpty());
	}

	@Test
	void aNameInTwoFiles_IsRefusedOnlyWhenNamesAreUniqueAcrossFiles() throws IOException {
		write("posts/server.yml", "rules:\n  title: Rules\n");
		write("posts/help.yml", "rules:\n  title: Help\n");
		ConfigPath posts = place("posts");

		assertEquals(2, reader.readFolder(posts, Entry.class, Uniqueness.PER_FILE).size());
		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
				() -> reader.readFolder(posts, Entry.class, Uniqueness.ACROSS_FILES));
		assertEquals("The entry rules is in posts/help and posts/server", refused.getMessage());
	}

	@Test
	void aPathOrNameThatIsNoId_IsRefused() throws IOException {
		write("posts/Server.yml", "rules:\n  title: Rules\n");
		write("other/server.yml", "Rules:\n  title: Rules\n");

		IllegalArgumentException path = assertThrows(IllegalArgumentException.class,
				() -> reader.readFolder(place("posts"), Entry.class, Uniqueness.PER_FILE));
		IllegalArgumentException name = assertThrows(IllegalArgumentException.class,
				() -> reader.readFolder(place("other"), Entry.class, Uniqueness.PER_FILE));

		assertEquals("The path posts/Server is no id: " + ConfigId.RULE, path.getMessage());
		assertEquals("The entry Rules of other/server is no id: " + ConfigId.RULE, name.getMessage());
	}

	@Test
	void anEntryThatDoesNotFit_IsNamedByItsFile() throws IOException {
		write("groups/events/winter.yml", "games:\n  parent: Hobbies\n");

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
				() -> reader.readFolder(place("groups"), Group.class, Uniqueness.PER_FILE));

		assertTrue(refused.getMessage().startsWith("groups/events/winter: The entry games"), refused.getMessage());
	}

	@Test
	void aFolderOfWholeFiles_GivesEachFileByItsPathCompletedByTheDefaults() throws IOException {
		write("groups/reasons.yml", "title: Reasons\n");
		write("groups/games/cards.yml", "{}\n");

		Map<String, Entry> files = reader.readFiles(place("groups"), () -> new Entry("none"));

		assertEquals(List.of("games/cards", "reasons"), List.copyOf(files.keySet()));
		assertEquals("Reasons", files.get("reasons").title);
		assertEquals("none", files.get("games/cards").title);
	}

	@Test
	void aWholeFileWhosePathIsNoId_IsRefused() throws IOException {
		write("groups/Reasons.yml", "title: Reasons\n");

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
				() -> reader.readFiles(place("groups"), () -> new Entry("none")));

		assertEquals("The path groups/Reasons is no id: " + ConfigId.RULE, refused.getMessage());
	}

	@Test
	void configIds_AreCheckedAsTheFileIsRead() throws IOException {
		write("groups.yml", "games:\n  parent: hobbies\n");
		write("wrong.yml", "games:\n  parent: Hobbies\n");

		Map<String, Group> groups = reader.readMap(place("groups"), Group.class);

		assertEquals(ConfigId.of("hobbies"), groups.get("games").parent);
		assertThrows(IllegalArgumentException.class, () -> reader.readMap(place("wrong"), Group.class));
	}

	@Test
	void configIds_AreCheckedAsMapKeys() {
		Ids ids = reader.parse("ids:\n  winter: 1\n", Ids.class);

		assertEquals(1, ids.ids.get(ConfigId.of("winter")));
		assertThrows(IllegalArgumentException.class, () -> reader.parse("ids:\n  Winter: 1\n", Ids.class));
	}

	@Test
	void aServersFile_GoesOverTheSharedOneOfItsPath() throws IOException {
		write("posts/rules.yml", "rules:\n  title: Rules\nguide:\n  title: Guide\n");
		write("own/posts/rules.yml", "rules:\n  title: Our rules\nguide: null\n");
		write("own/posts/events.yml", "advent:\n  title: Advent\n");

		Map<String, Map<String, Entry>> files = reader.readFolder(server().resolve("posts"), Entry.class, Uniqueness.ACROSS_FILES);

		assertEquals(List.of("events", "rules"), List.copyOf(files.keySet()));
		assertEquals(List.of("rules"), List.copyOf(files.get("rules").keySet()));
		assertEquals("Our rules", files.get("rules").get("rules").title);
	}

	@Test
	void aNameSharedInOneFileAndTheServersInAnother_IsRefused() throws IOException {
		write("posts/rules.yml", "rules:\n  title: Rules\n");
		write("own/posts/server.yml", "rules:\n  title: Our rules\n");

		assertThrows(IllegalArgumentException.class,
				() -> reader.readFolder(server().resolve("posts"), Entry.class, Uniqueness.ACROSS_FILES));
	}

	private ConfigPath server() {
		return ConfigPath.of(folder, folder.resolve("own"));
	}

	private ConfigPath place(String name) {
		return ConfigPath.of(folder).resolve(name);
	}

	private void write(String path, String content) throws IOException {
		Path file = folder.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}

	private static final class Entry {
		private final String title;

		@JsonCreator
		Entry(@JsonProperty("title") String title) {
			this.title = title;
		}
	}

	private static final class Group {
		private final ConfigId parent;

		@JsonCreator
		Group(@JsonProperty("parent") ConfigId parent) {
			this.parent = parent;
		}
	}

	private static final class Ids {
		private final Map<ConfigId, Integer> ids;

		@JsonCreator
		Ids(@JsonProperty("ids") Map<ConfigId, Integer> ids) {
			this.ids = ids;
		}
	}
}
