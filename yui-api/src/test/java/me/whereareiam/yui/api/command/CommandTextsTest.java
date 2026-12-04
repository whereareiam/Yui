package me.whereareiam.yui.api.command;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandTextsTest {
	@Test
	void keysYuisOwnCommandsUnderCommands() {
		CommandTexts texts = CommandTexts.of(CommandTexts.CORE, "update-check");

		assertEquals("commands.update-check.description", texts.description().getKey());
		assertEquals("commands.update-check.example", texts.example().getKey());
	}

	@Test
	void keysAPluginsCommandsUnderItsId() {
		CommandTexts texts = CommandTexts.of("onboarding", "verify");

		assertEquals("onboarding.commands.verify.description", texts.description().getKey());
		assertEquals("onboarding.commands.verify.example", texts.example().getKey());
	}

	@Test
	void keysAnArgumentUnderTheCommandsVariables() {
		CommandTexts texts = CommandTexts.of("onboarding", "verify");

		assertEquals("onboarding.commands.verify.variables.user", texts.variable("user").getKey());
	}
}
