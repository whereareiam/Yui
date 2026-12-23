package me.whereareiam.yui.rooms.model;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads {@code rooms.yml} the way Yui reads it for the plugin.
 */
class RoomSettingsTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader =
			new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, RoomSettingsTest::atlas));

	@Test
	void theAgreedShape_IsRead() throws IOException {
		Files.writeString(folder.resolve("rooms.yml"), """
				doors: [new-room, "123456789012345679"]
				category: rooms
				defaults:
				  limit: 5
				  leaving: ask
				waits:
				  answer: 5m
				presets: 3
				embeds:
				  panel: { thumbnail: "https://example.org/door.png" }
				""");

		RoomSettings settings = reader.read(ConfigPath.of(folder).resolve("rooms"), RoomSettings.builder().build());

		assertEquals(List.of(ChannelRef.of("new-room"), ChannelRef.of("123456789012345679")), settings.getDoors());
		assertEquals(CategoryRef.of("rooms"), settings.getCategory());
		assertEquals(5, settings.getDefaults().getLimit());
		assertEquals(Departure.ASK, settings.getDefaults().getLeaving());
		assertEquals(Departure.PASS_ON, settings.getDefaults().unanswered());
		assertEquals(Duration.ofMinutes(5), settings.getWaits().getAnswer());
		assertEquals(3, settings.getPresets());
		assertEquals("primary", settings.getEmbeds().getPanel().getBase());
		assertEquals("https://example.org/door.png", settings.getEmbeds().getPanel().getThumbnail());
	}

	@Test
	void aMissingFile_TakesTheDefaults() {
		RoomSettings settings = reader.read(ConfigPath.of(folder).resolve("rooms"), RoomSettings.builder().build());

		assertTrue(settings.getDoors().isEmpty());
		assertNull(settings.getCategory());
		assertEquals(0, settings.getDefaults().getLimit());
		assertEquals(Departure.PASS_ON, settings.getDefaults().getLeaving());
		assertEquals(Duration.ofMinutes(2), settings.getWaits().getAnswer());
		assertEquals(5, settings.getPresets());
	}

	@Test
	void aSettingLeftEmpty_TakesItsDefault() throws IOException {
		Files.writeString(folder.resolve("rooms.yml"), "doors:\ndefaults:\nwaits:\npresets:\nembeds:\n");

		RoomSettings settings = reader.read(ConfigPath.of(folder).resolve("rooms"), RoomSettings.builder().build());

		assertTrue(settings.getDoors().isEmpty());
		assertEquals(Duration.ofMinutes(2), settings.getWaits().getAnswer());
		assertEquals(Departure.PASS_ON, settings.getDefaults().getLeaving());
		assertEquals(5, settings.getPresets());
		assertEquals("primary", settings.getEmbeds().getPanel().getBase());
	}

	@Test
	void passTo_IsNoServerDefault_AndPassesOn() throws IOException {
		Files.writeString(folder.resolve("rooms.yml"), "defaults:\n  leaving: pass-to\n");

		RoomSettings settings = reader.read(ConfigPath.of(folder).resolve("rooms"), RoomSettings.builder().build());

		assertEquals(Departure.PASS_ON, settings.getDefaults().getLeaving());
	}

	private static MappedAtlas atlas() {
		return MappedAtlas.empty()
				.with("new-room", DiscordKind.CHANNEL, 123456789012345678L)
				.with("rooms", DiscordKind.CATEGORY, 123456789012345680L);
	}
}
