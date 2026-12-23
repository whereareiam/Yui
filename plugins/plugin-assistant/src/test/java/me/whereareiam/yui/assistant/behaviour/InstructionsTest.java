package me.whereareiam.yui.assistant.behaviour;

import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstructionsTest {
	@TempDir
	Path folder;

	@Test
	void theLayers_AreRulesThenPersonaThenTheAgentsOwn() throws IOException {
		Files.writeString(folder.resolve("rules.md"), "Be kind.\n");
		Files.writeString(Files.createDirectories(folder.resolve("personas")).resolve("yui.md"), "You are Yui, warm and curious.");
		AgentEntry entry = new AgentEntry();
		entry.setPersona("yui");
		entry.setInstructions("Keep it short.");
		entry.setTopics(List.of("Yui", "Socialismus and its add-ons"));

		String instructions = Instructions.compose(ConfigPath.of(folder), "chatty", entry);

		assertEquals("Be kind.\n\nYou are Yui, warm and curious.\n\nKeep it short.\n\nYour topics: Yui, Socialismus and its add-ons.",
				instructions);
	}

	@Test
	void aServersOwnFiles_GoBeforeTheSharedOnes_EachAsAWhole() throws IOException {
		Path own = Files.createDirectories(folder.resolve("servers/friends"));
		Files.writeString(folder.resolve("rules.md"), "Be kind.");
		Files.writeString(Files.createDirectories(folder.resolve("personas")).resolve("yui.md"), "You are Yui.");
		Files.writeString(own.resolve("rules.md"), "Be cheerful.");
		AgentEntry entry = new AgentEntry();
		entry.setPersona("yui");

		assertEquals("Be cheerful.\n\nYou are Yui.", Instructions.compose(ConfigPath.of(folder, own), "chatty", entry));
	}

	@Test
	void withoutRulesMd_ThePluginsOwnRulesApplyAndHideTheModel() {
		AgentEntry entry = new AgentEntry();
		entry.setMode(AgentMode.HELP);

		String instructions = Instructions.compose(ConfigPath.of(folder), "helper", entry);

		assertEquals(Instructions.RULES, instructions);
		assertTrue(instructions.contains("never name Claude, Anthropic, Haiku, GPT"));
		assertTrue(instructions.contains("decline whole programs"));
	}

	@Test
	void aPersonaWithoutAFile_StopsTheAgent() {
		AgentEntry entry = new AgentEntry();
		entry.setPersona("asuna");

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
				() -> Instructions.compose(ConfigPath.of(folder), "chatty", entry));

		assertTrue(refused.getMessage().contains("personas/asuna.md"), refused.getMessage());
	}
}
