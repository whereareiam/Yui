package me.whereareiam.yui.tickets.model;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.style.model.config.StyleColor;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reads {@code settings.yml} the way Yui reads it for the plugin.
 */
class TicketSettingsTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));

	@Test
	void theSettings_TakeTheDefaultsForWhatTheFileLeavesOut() throws IOException {
		Files.writeString(folder.resolve("settings.yml"), """
				parent: "80"
				close:
				  idle: 2d
				embeds:
				  open: my-ticket
				  closed: { color: "#000000" }
				""");

		TicketSettings settings = reader.read(ConfigPath.of(folder).resolve("settings"), new TicketSettings());

		assertEquals(ChannelRef.of("80"), settings.getParent());
		assertEquals(2, settings.getClose().getIdle().toDays());
		assertEquals(1, settings.getClose().getSolved().toDays());
		assertEquals(3, settings.getLimit().getOpen());
		assertEquals("my-ticket", settings.getEmbeds().getOpen().getBase());
		assertEquals("secondary", settings.getEmbeds().getClosed().getBase());
		assertEquals(StyleColor.hex("#000000"), settings.getEmbeds().getClosed().getColor());
		assertEquals("secondary", settings.getEmbeds().getClosing().getBase());
	}
}
