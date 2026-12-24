package me.whereareiam.yui.common.panel.config;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.panel.type.PanelButtonStyle;
import me.whereareiam.yui.api.panel.type.PanelKind;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads the panels of a file in {@code panels/} the way Yui reads them, with their defaults and their buttons.
 */
class PanelSettingsTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));

	@Test
	void panel_TakesItsSettingsAndTheDefaults() throws IOException {
		Files.writeString(folder.resolve("server.yml"), """
				rules:
				  channel: "1"
				  kind: pinned
				  translate: true
				chat-guide:
				  channel: "2"
				  kind: newest
				  style: info
				  newest:
				    after: 30
				    quiet: 5m
				notice:
				  channel: "3"
				  style: { extends: warning, thumbnail: "https://example.org/cat.png" }
				""");

		Map<String, PanelSettings> panels = reader.readMap(ConfigPath.of(folder).resolve("server"), PanelSettings.class);
		PanelSettings rules = panels.get("rules");
		PanelSettings guide = panels.get("chat-guide");
		PanelSettings notice = panels.get("notice");

		assertEquals(PanelKind.PINNED, rules.getKind());
		assertEquals("primary", rules.getStyle().getBase());
		assertTrue(rules.isTranslate());
		assertEquals(15, rules.getNewest().getAfter());

		assertEquals(PanelKind.NEWEST, guide.getKind());
		assertEquals("info", guide.getStyle().getBase());
		assertEquals("https://example.org/cat.png", notice.getStyle().getThumbnail());
		assertFalse(guide.isTranslate());
		assertEquals(30, guide.getNewest().getAfter());
		assertEquals(5, guide.getNewest().getQuiet().toMinutes());
	}

	@Test
	void panel_TakesItsButtons() throws IOException {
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
				      style: secondary
				""");

		PanelSettings guide = reader.readMap(ConfigPath.of(folder).resolve("help"), PanelSettings.class).get("help-guide");
		List<PanelSettings.ButtonSettings> buttons = guide.getButtons();

		assertEquals("tickets:open", buttons.get(0).getAction());
		assertEquals(Map.of("topic", "socialismus"), buttons.get(0).getWith());
		assertEquals(1, buttons.get(0).getRequires().getConditions().items().size());
		assertNull(buttons.get(0).getStyle());
		assertEquals(PanelButtonStyle.SECONDARY, buttons.get(1).getStyle());
		assertEquals(Map.of(), buttons.get(1).getWith());
		assertTrue(buttons.get(1).getRequires().getConditions().items().isEmpty());
	}
}
