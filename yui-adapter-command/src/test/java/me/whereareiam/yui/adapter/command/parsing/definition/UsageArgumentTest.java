package me.whereareiam.yui.adapter.command.parsing.definition;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsageArgumentTest {
	@Test
	void parsesVariablesFromUsageString() {
		// when
		List<UsageArgument> tokens = UsageArgument.parse("<name> [optional] <required>");

		// then
		assertEquals(3, tokens.size(), "Should parse 3 variable tokens");

		UsageArgument nameToken = tokens.getFirst();
		assertEquals("name", nameToken.getName());
		assertTrue(nameToken.isRequired(), "name should be required");
		assertFalse(nameToken.isGreedy(), "name should not be greedy");

		UsageArgument optionalToken = tokens.get(1);
		assertEquals("optional", optionalToken.getName());
		assertFalse(optionalToken.isRequired(), "optional should not be required");

		UsageArgument requiredToken = tokens.get(2);
		assertEquals("required", requiredToken.getName());
		assertTrue(requiredToken.isRequired(), "required should be required");
	}

	@Test
	void ignoresPlaceholderTokensInUsage() {
		// when: parsing usage with {command} placeholder (e.g., "{command} {alias}" means
		// the root command name will be substituted here, like "yui reload")
		List<UsageArgument> tokens = UsageArgument.parse("{command} <name>");

		// then: should ignore {command} placeholder during variable parsing
		// (it's used for command path construction, not as a variable)
		assertEquals(1, tokens.size(), "Should only parse actual variables, ignoring placeholders");
		assertEquals("name", tokens.getFirst().getName());
	}

	@Test
	void ignoresAliasPlaceholderInUsage() {
		// when: parsing usage with {alias} placeholder (e.g., "{command} {alias}" means
		// "yui reload" where "reload" is the command's alias)
		List<UsageArgument> tokens = UsageArgument.parse("{command} {alias} <name>");

		// then: should ignore both {command} and {alias} placeholders during variable parsing
		assertEquals(1, tokens.size(), "Should only parse actual variables, ignoring placeholders");
		assertEquals("name", tokens.getFirst().getName());
	}

	@Test
	void handlesGreedyVariables() {
		// when
		List<UsageArgument> tokens = UsageArgument.parse("<message...>");

		// then
		assertEquals(1, tokens.size());
		UsageArgument token = tokens.getFirst();
		assertEquals("message", token.getName());
		assertTrue(token.isGreedy(), "message should be greedy");
		assertTrue(token.isRequired(), "message should be required");
	}
}
