package me.whereareiam.yui.common.command.config;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.command.CommandDefaults;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.type.CommandCategory;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads a context's {@code commands.yml} over the defaults its beans declare, the way Yui reads its own and each
 * plugin's.
 */
class CommandFileTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));

	@Test
	void withoutAFile_TheDefaultsAreTheDefinitions() {
		CommandFile file = file(List.of(defaults("hello", "verify")));

		assertEquals(List.of("hello", "verify"), file.definitions().keySet().stream().sorted().toList());
		assertTrue(file.definitions().get("hello").isEnabled());
	}

	@Test
	void theFile_ChangesTheDefaults_AndIsReadAgainOnReload() throws IOException {
		CommandFile file = file(List.of(defaults("hello")));
		Files.writeString(folder.resolve("commands.yml"), "commands:\n  hello:\n    enabled: false\n");
		assertFalse(file.definitions().get("hello").isEnabled());
		assertEquals(List.of("hello"), file.definitions().get("hello").getAliases());

		Files.writeString(folder.resolve("commands.yml"), "commands:\n  hello:\n    aliases: [hi]\n");
		file.reload();

		assertEquals(List.of("hi"), file.definitions().get("hello").getAliases());
	}

	@Test
	void twoDefaultsOfOneCommand_AreRefused() {
		CommandFile file = file(List.of(defaults("hello"), defaults("hello")));

		IllegalStateException refused = assertThrows(IllegalStateException.class, file::definitions);
		assertEquals("Two defaults of greeting define the command hello", refused.getMessage());
	}

	private CommandFile file(List<CommandDefaults> defaults) {
		return new CommandFile("greeting", Source.EXTERNAL, ConfigPath.of(folder).resolve("commands"), defaults, reader);
	}

	private static CommandDefaults defaults(String... ids) {
		Map<String, CommandDefinition> commands = new LinkedHashMap<>();
		for (String id : ids)
			commands.put(id, CommandDefinition.builder()
					.enabled(true)
					.aliases(List.of(id))
					.usage("{alias}")
					.category(CommandCategory.FUN)
					.build());

		return () -> commands;
	}
}
