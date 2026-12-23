package me.whereareiam.yui.common.configuration;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.installation.api.SettingOrigins;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LayeredSettingOriginsTest {
	@TempDir
	private Path data;
	private SettingOrigins origins;

	@BeforeEach
	void setUp() throws IOException {
		Path own = Files.createDirectories(data.resolve("servers/friends"));
		origins = new LayeredSettingOrigins(
				ConfigPath.of(data, own),
				ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty)
		);
		Files.writeString(data.resolve("example.yml"), """
				locale: en-US
				web:
				  port: 8080
				  address: 0.0.0.0
				intents: [A, B]
				topics:
				  help: Help
				  rules: Rules
				""");
		Files.writeString(own.resolve("example.yml"), """
				web:
				  port: 9090
				intents: [A]
				topics:
				  rules: null
				""");
	}

	@Test
	void eachSetting_ComesFromTheLastFileThatNamesIt() {
		assertEquals(Map.of(
				"locale", "example.yml",
				"web.port", "servers/friends/example.yml",
				"web.address", "example.yml",
				"intents", "servers/friends/example.yml",
				"topics.help", "example.yml"
		), origins.of("example"));
	}

	@Test
	void aFileThatIsNowhere_HasNoSettings() {
		assertEquals(Map.of(), origins.of("plugins/feeds/feeds"));
	}

	@Test
	void aPathOutOfTheFolder_OrIntoAnotherServers_IsRefused() {
		for (String path : List.of("../secrets", "/etc/passwd", "servers/others/settings", ""))
			assertThrows(IllegalArgumentException.class, () -> origins.of(path), path);
	}
}
