package me.whereareiam.yui.posts.model;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.config.ConfiguraReader;
import me.whereareiam.yui.posts.api.type.PostKind;
import me.whereareiam.yui.posts.api.type.PostStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads the files of {@code posts/} the way Yui reads them for the plugin, and checks their names.
 */
class PostFilesTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));

	@Test
	void post_TakesItsSettingsAndTheDefaults() throws IOException {
		Files.writeString(folder.resolve("server.yml"), """
				rules:
				  channel: "1"
				  translate: true
				chat-guide:
				  channel: "2"
				  kind: newest
				  style: info
				  newest:
				    after: 30
				    quiet: 5m
				""");

		Map<String, PostSettings> posts = reader.readMap(folder.resolve("server"), PostSettings.class);
		PostSettings rules = posts.get("rules");
		PostSettings guide = posts.get("chat-guide");

		assertEquals(PostKind.KEPT, rules.getKind());
		assertEquals(PostStyle.PRIMARY, rules.getStyle());
		assertTrue(rules.isTranslate());
		assertEquals(15, rules.getNewest().getAfter());

		assertEquals(PostKind.NEWEST, guide.getKind());
		assertEquals(PostStyle.INFO, guide.getStyle());
		assertFalse(guide.isTranslate());
		assertEquals(30, guide.getNewest().getAfter());
		assertEquals(5, guide.getNewest().getQuiet().toMinutes());
	}

	@Test
	void post_TakesItsButtons() throws IOException {
		Files.writeString(folder.resolve("help.yml"), """
				help-guide:
				  channel: "3"
				  buttons:
				    - action: tickets:open
				      with:
				        topic: socialismus
				      requires:
				        - audience: customer
				    - action: tickets:list
				""");

		PostSettings guide = reader.readMap(folder.resolve("help"), PostSettings.class).get("help-guide");
		List<PostSettings.ButtonSettings> buttons = guide.getButtons();

		assertEquals("tickets:open", buttons.get(0).getAction());
		assertEquals(Map.of("topic", "socialismus"), buttons.get(0).getWith());
		assertEquals(1, buttons.get(0).getRequires().getConditions().items().size());
		assertEquals(Map.of(), buttons.get(1).getWith());
		assertTrue(buttons.get(1).getRequires().getConditions().items().isEmpty());
	}

	@Test
	void files_RefuseOnePostNamedInTwoFiles() {
		Map<String, Map<String, PostSettings>> files = Map.of(
				"server", Map.of("rules", settings()),
				"events/winter", Map.of("rules", settings())
		);

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> new PostFiles(files));

		assertTrue(refused.getMessage().contains("rules"));
	}

	@Test
	void files_RefuseNamesThatCannotNameTexts() {
		assertThrows(IllegalArgumentException.class, () -> new PostFiles(Map.of("server", Map.of("Rules", settings()))));
		assertThrows(IllegalArgumentException.class, () -> new PostFiles(Map.of("my.files", Map.of("rules", settings()))));
	}

	@Test
	void files_TakePostsFromFoldersToo() {
		PostFiles files = new PostFiles(Map.of("events/winter", Map.of("advent", settings())));

		assertTrue(files.getFiles().get("events/winter").containsKey("advent"));
	}

	private static PostSettings settings() {
		return PostSettings.builder().channel(ChannelRef.of("1")).build();
	}
}
