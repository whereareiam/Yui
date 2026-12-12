package me.whereareiam.yui.assistant.behaviour;

import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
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
	void theLayers_AreRulesThenPersonaThenTheAgentsOwnThenSilence() throws IOException {
		Files.writeString(folder.resolve("rules.md"), "Be kind.\n");
		Files.writeString(Files.createDirectories(folder.resolve("personas")).resolve("yui.md"), "You are Yui, warm and curious.");
		AgentEntry entry = new AgentEntry();
		entry.setPersona("yui");
		entry.setInstructions("Keep it short.");
		entry.setTopics(List.of("Yui", "Socialismus and its add-ons"));

		String instructions = Instructions.compose(folder, "chatty", entry);

		assertEquals("Be kind.\n\nYou are Yui, warm and curious.\n\nKeep it short.\n\nYour topics: Yui, Socialismus and its add-ons.\n\n"
				+ Instructions.LISTENING, instructions);
	}

	@Test
	void withoutRulesMd_ThePluginsOwnRulesApplyAndHideTheModel() {
		AgentEntry entry = new AgentEntry();
		entry.setMode(AgentMode.HELP);

		String instructions = Instructions.compose(folder, "helper", entry);

		assertEquals(Instructions.RULES, instructions);
		assertTrue(instructions.contains("never name Claude, Anthropic, Haiku, GPT"));
		assertTrue(instructions.contains("decline whole programs"));
	}

	@Test
	void aPersonaWithoutAFile_StopsTheAgent() {
		AgentEntry entry = new AgentEntry();
		entry.setPersona("asuna");

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
				() -> Instructions.compose(folder, "chatty", entry));

		assertTrue(refused.getMessage().contains("personas/asuna.md"), refused.getMessage());
	}
}
