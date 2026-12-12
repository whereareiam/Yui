package me.whereareiam.yui.adapter.command.parsing.definition;

import me.whereareiam.yui.adapter.command.TestCommandManager;
import me.whereareiam.yui.adapter.command.manager.YuiCommandMetaKeys;
import me.whereareiam.yui.adapter.command.parsing.annotation.YuiAnnotationParser;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.key.CloudKey;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CommandDefinitionParser}.
 */
class CommandDefinitionParserTest {
	private static final class TestCommands {
		@Definition("test-main")
		@Command("test <name> [optional]")
		public void command(CommandContext<Object> ctx, @Argument("name") String name, @Argument("optional") String optional) {
			// no-op
		}
	}

	@Test
	void parsesSingleWordAliases() {
		// given
		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		CommandManager<Object> parseManager = new TestCommandManager();
		YuiAnnotationParser<Object> annotationParser = YuiAnnotationParser.create(parseManager, Object.class);

		CommandDefinition definition = CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("cfgmain", "cfgm"))
				.usage("<name>")
				.build();

		org.incendo.cloud.Command<Object> parsedCommand = annotationParser.parse(new TestCommands()).iterator().next();

		// when
		var builders = parser.applyOverrides(
				definition,
				"test-main",
				parsedCommand,
				null
		);

		builders.forEach(manager::command);
		Collection<org.incendo.cloud.Command<Object>> commands = manager.commands();
		assertEquals(2, commands.size(), "Should register two commands");
		org.incendo.cloud.Command<Object> built = commands.iterator().next();
		assertEquals("cfgmain", built.rootComponent().name(), "Primary alias should be root");
	}

	@Test
	void parsesMultiWordAliasesAsSubcommands() {
		// given
		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		
		// Use a command with no arguments to avoid issues
		class NoArgCommand {
			@Definition("test-noarg")
			@Command("test")
			public void command(CommandContext<Object> ctx) {
				// no-op
			}
		}
		
		CommandManager<Object> parseManager = new TestCommandManager();
		YuiAnnotationParser<Object> annotationParser = YuiAnnotationParser.create(parseManager, Object.class);
		org.incendo.cloud.Command<Object> parsedCommand = annotationParser.parse(new NoArgCommand()).iterator().next();

		CommandDefinition definition = CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("config reload", "config save"))
				.usage("")
				.build();

		// when
		var builders = parser.applyOverrides(
				definition,
				"test-main",
				parsedCommand,
				null
		);

		builders.forEach(manager::command);
		Collection<org.incendo.cloud.Command<Object>> commands = manager.commands();
		assertEquals(1, commands.size(), "Should register one command for grouped multi-word aliases");
		var built = commands.iterator().next();
		assertEquals("config", built.rootComponent().name(), "Root should be config");
		assertTrue(built.components().stream()
				.skip(1)
				.anyMatch(c -> c.type() == CommandComponent.ComponentType.LITERAL
						&& (c.name().equals("reload") || c.name().equals("save"))),
				"Should contain reload or save literal");
	}

	@Test
	void appliesDefinitionMetadata() {
		// given
		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		CommandManager<Object> parseManager = new TestCommandManager();
		YuiAnnotationParser<Object> annotationParser = YuiAnnotationParser.create(parseManager, Object.class);

		CommandDefinition definition = CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("test"))
				.usage("")
				.build();

		org.incendo.cloud.Command<Object> parsedCommand = annotationParser.parse(new TestCommands()).iterator().next();

		// when
		var builders = parser.applyOverrides(
				definition,
				"test-main",
				parsedCommand,
				null
		);
		builders.forEach(manager::command);

		// then
		org.incendo.cloud.Command<Object> command = manager.commands().iterator().next();
		CloudKey<String> key = YuiCommandMetaKeys.DEFINITION;
		String definitionId = command.commandMeta().optional(key).orElse(null);
		assertEquals("test-main", definitionId, "Definition ID should be set in metadata");

		// The description is the key of the command's text
		String description = command.commandDescription().description().textDescription();
		assertEquals("commands.test-main.description", description);
	}

	@Test
	void doesNotRegisterDisabledDefinitions() {
		// given: start with a fresh manager to ensure no previous commands
		CommandManager<Object> manager = new TestCommandManager();
		assertEquals(0, manager.commands().size(), "Manager should start empty");
		
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		CommandManager<Object> parseManager = new TestCommandManager();
		YuiAnnotationParser<Object> annotationParser = YuiAnnotationParser.create(parseManager, Object.class);

		CommandDefinition disabled = CommandDefinition.builder()
				.enabled(false)
				.aliases(List.of("disabled"))
				.usage("")
				.build();

		org.incendo.cloud.Command<Object> parsedCommand = annotationParser.parse(new TestCommands()).iterator().next();

		// when
		var builders = parser.applyOverrides(
				disabled,
				"test-disabled",
				parsedCommand,
				null
		);
		builders.forEach(manager::command);

		// then: should still be empty because definition is disabled
		assertEquals(0, manager.commands().size(), "Disabled definition should not register commands");
	}

	@Test
	void registersWithRootCommand() {
		// given
		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		String root = "yui";
		
		// Use a command with no arguments
		class NoArgCommand {
			@Definition("test-help")
			@Command("help")
			public void command(CommandContext<Object> ctx) {
				// no-op
			}
		}
		
		CommandManager<Object> parseManager = new TestCommandManager();
		YuiAnnotationParser<Object> annotationParser = YuiAnnotationParser.create(parseManager, Object.class);
		org.incendo.cloud.Command<Object> parsedCommand = annotationParser.parse(new NoArgCommand()).iterator().next();

		CommandDefinition definition = CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("help", "h"))
				.usage("")
				.build();

		var builders = parser.applyOverrides(
				definition,
				"test-help",
				parsedCommand,
				root
		);
		builders.forEach(manager::command);

		Collection<org.incendo.cloud.Command<Object>> commands = manager.commands();
		assertFalse(commands.isEmpty(), "Should register at least one command");
		boolean allUnderRoot = commands.stream()
				.allMatch(cmd -> cmd.rootComponent().name().equals("yui"));
		assertTrue(allUnderRoot, "All commands should be under root 'yui'");
	}

	@Test
	void registersSingleWordAliasUnderRootCommand() {
		// given: This test covers the Discord scenario where "reload" should be "/yui reload"
		// not "/reload" when root command is "yui"
		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		String root = "yui";
		
		// Use a command with no arguments
		class ReloadCommand {
			@Definition("test-reload")
			@Command("reload")
			public void command(CommandContext<Object> ctx) {
				// no-op
			}
		}
		
		CommandManager<Object> parseManager = new TestCommandManager();
		YuiAnnotationParser<Object> annotationParser = YuiAnnotationParser.create(parseManager, Object.class);
		org.incendo.cloud.Command<Object> parsedCommand = annotationParser.parse(new ReloadCommand()).iterator().next();

		CommandDefinition definition = CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("reload"))
				.usage("")
				.build();

		var builders = parser.applyOverrides(
				definition,
				"test-reload",
				parsedCommand,
				root
		);
		builders.forEach(manager::command);

		Collection<org.incendo.cloud.Command<Object>> commands = manager.commands();
		assertEquals(1, commands.size(), "Should register exactly one command");

		org.incendo.cloud.Command<Object> command = commands.iterator().next();
		
		assertEquals("yui", command.rootComponent().name(), 
				"Command should be registered under root 'yui', not as standalone '/reload'");
		
		boolean hasReloadSubcommand = command.components().stream()
				.skip(1)
				.anyMatch(c -> c.name().equals("reload"));
		assertTrue(hasReloadSubcommand, "Should have 'reload' as subcommand under 'yui'");
	}

	@Test
	void mapsVariablesFromUsageToComponents() {
		// given: use a command with only one variable to avoid duplicate chain issues
		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		
		class SingleArgCommand {
			@Definition("test-single")
			@Command("test <name>")
			public void command(CommandContext<Object> ctx, @Argument("name") String name) {
				// no-op
			}
		}
		
		CommandManager<Object> parseManager = new TestCommandManager();
		YuiAnnotationParser<Object> annotationParser = YuiAnnotationParser.create(parseManager, Object.class);
		org.incendo.cloud.Command<Object> parsedCommand = annotationParser.parse(new SingleArgCommand()).iterator().next();

		CommandDefinition definition = CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("test"))
				.usage("<name>")
				.build();

		var builders = parser.applyOverrides(
				definition,
				"test-single",
				parsedCommand,
				null
		);
		builders.forEach(manager::command);

		org.incendo.cloud.Command<Object> command = manager.commands().iterator().next();
		boolean hasName = command.components().stream()
				.anyMatch(c -> c.type() != CommandComponent.ComponentType.LITERAL && c.name().equals("name"));

		assertTrue(hasName, "Command should have 'name' variable");
	}

}

