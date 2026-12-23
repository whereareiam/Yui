package me.whereareiam.yui.adapter.command.registration;

import me.whereareiam.yui.adapter.command.TestCommandManager;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.definition.DefinitionProviderRegistry;
import me.whereareiam.yui.adapter.command.definition.ProvidedDefinition;
import me.whereareiam.yui.adapter.command.manager.YuiCommandMetaKeys;
import me.whereareiam.yui.adapter.command.parsing.definition.CommandDefinitionParser;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.DefinitionProvider;
import me.whereareiam.yui.api.command.model.CommandCooldown;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.CommandCategory;
import me.whereareiam.yui.api.type.Source;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.key.CloudKey;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
class AnnotationCommandRegistrarIntegrationTest {
	private record TestDefinitionProvider(String id, Source source, Map<String, CommandDefinition> definitions)
			implements DefinitionProvider {
	}

	private static final class InternalCmd {
		@Definition("internal-cmd")
		@Command("internal")
		public void cmd(CommandContext<Object> ctx) {}
	}

	private static final class PluginCmdEnabled {
		@Definition("plugin-enabled")
		@Command("plugA")
		public void cmd(CommandContext<Object> ctx) {}
	}

	private static final class PluginCmdDisabled {
		@Definition("plugin-disabled")
		@Command("plugB")
		public void cmd(CommandContext<Object> ctx) {}
	}

	private static final class PluginCmdUpdated {
		@Definition("plugin-updated")
		@Command("plugC")
		public void cmd(CommandContext<Object> ctx) {}
	}

	@Test
	void registersWhenNoDefinitionId() {
		class NoDefinitionCmd {
			@Command("ping")
			public void cmd(CommandContext<Object> ctx) {}
		}

		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		AnnotationCommandRegistrar<Object> registrar =
				new AnnotationCommandRegistrar<>(parser, Object.class, _ -> null, _ -> Optional.empty());

		registrar.register(new NoDefinitionCmd());

		Collection<org.incendo.cloud.Command<Object>> commands = manager.commands();
		assertEquals(1, commands.size(), "Command should be registered even without definition id");
		CloudKey<String> key = YuiCommandMetaKeys.DEFINITION;
		assertFalse(commands.iterator().next().commandMeta().optional(key).isPresent(), "Definition meta should be absent");
	}

	@Test
	void registersWhenDefinitionMissing() {
		class MissingDefCmd {
			@Definition("missing")
			@Command("hello")
			public void cmd(CommandContext<Object> ctx) {}
		}

		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		AnnotationCommandRegistrar<Object> registrar =
				new AnnotationCommandRegistrar<>(parser, Object.class, _ -> null, _ -> Optional.empty());

		registrar.register(new MissingDefCmd());

		Collection<org.incendo.cloud.Command<Object>> commands = manager.commands();
		assertEquals(1, commands.size());
		CloudKey<String> key = YuiCommandMetaKeys.DEFINITION;
		assertEquals("missing", commands.iterator().next().commandMeta().optional(key).orElse(null),
				"Definition meta should reflect @Definition even if lookup is missing");
	}

	@Test
	void skipsWhenDefinitionDisabled() {
		class DisabledCmd {
			@Definition("off")
			@Command("offcmd")
			public void cmd(CommandContext<Object> ctx) {}
		}

		CommandDefinition disabled = CommandDefinition.builder()
				.enabled(false)
				.aliases(List.of("offcmd"))
				.usage("")
				.category(CommandCategory.NONE)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(0), null))
				.build();

		Map<String, CommandDefinition> defs = new HashMap<>();
		defs.put("off", disabled);

		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		AnnotationCommandRegistrar<Object> registrar =
				new AnnotationCommandRegistrar<>(parser, Object.class, defs::get, _ -> Optional.empty());

		registrar.register(new DisabledCmd());

		assertEquals(0, manager.commands().size(), "Disabled definition should prevent registration");
	}

	@Test
	void registersWithRootWhenEnabledAndUsageContainsCommand() {
		class ReloadCmd {
			@Definition("reload-def")
			@Command("reload")
			public void cmd(CommandContext<Object> ctx) {}
		}

		CommandDefinition enabled = CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("reload"))
				.usage("{command} reload")
				.category(CommandCategory.NONE)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(0), null))
				.build();

		Map<String, CommandDefinition> defs = Map.of("reload-def", enabled);

		CommandManager<Object> manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		AnnotationCommandRegistrar<Object> registrar =
				new AnnotationCommandRegistrar<>(parser, Object.class, defs::get, _ -> Optional.of("yui"));

		registrar.register(new ReloadCmd());

		Collection<org.incendo.cloud.Command<Object>> commands = manager.commands();
		assertEquals(1, commands.size(), "Should register enabled command");
		org.incendo.cloud.Command<Object> cmd = commands.iterator().next();
		assertEquals("yui", cmd.rootComponent().name(), "Root should be set from provided root");
		assertTrue(cmd.components().stream().anyMatch(c ->
				c.type() == CommandComponent.ComponentType.LITERAL && c.name().equals("reload")),
				"Reload literal should be present as subcommand under root");
	}

	@Test
	void registersProvidedDefinitionsAcrossReloads() {
		// initial internal provider
		CommandDefinition internalDef = def(true, List.of("internal"));
		TestDefinitionProvider internalProvider =
				new TestDefinitionProvider("internal", Source.INTERNAL, Map.of("internal-cmd", internalDef));

		DefinitionProviderRegistry registry = simpleProvider(internalProvider);
		CommandDefinitionRegistry defRegistry = new CommandDefinitionRegistry();

		// initial registration (internal only)
		TestCommandManager manager = registerAll(registry, defRegistry, List.of(new InternalCmd()));
		assertEquals(1, manager.commands().size());
		assertTrue(defRegistry.get("internal-cmd").isPresent(), "Internal def present");
		assertDescription(manager, "internal", "commands.internal-cmd.description");

		// add plugin provider (one enabled, one disabled)
		CommandDefinition pluginEnabledV1 = def(true, List.of("plugA"));
		CommandDefinition pluginDisabled = def(false, List.of("plugB"));
		TestDefinitionProvider pluginProviderV1 = new TestDefinitionProvider("plugin:demo", Source.EXTERNAL,
				Map.of("plugin-enabled", pluginEnabledV1, "plugin-disabled", pluginDisabled));
		registry.addExternalProvider(pluginProviderV1);

		manager = registerAll(registry, defRegistry, List.of(new InternalCmd(), new PluginCmdEnabled(), new PluginCmdDisabled()));
		assertEquals(2, manager.commands().size(), "Internal + enabled plugin");
		assertTrue(defRegistry.get("plugin-enabled").isPresent());
		assertTrue(defRegistry.get("plugin-disabled").isPresent());
		assertTrue(defRegistry.get("internal-cmd").isPresent());
		assertDescription(manager, "plugA", "commands.plugin-enabled.description");
		assertDescription(manager, "internal", "commands.internal-cmd.description");

		// the plugin provider again, with a new definition
		CommandDefinition pluginEnabledV2 = def(true, List.of("plugA"));
		TestDefinitionProvider pluginProviderV2 = new TestDefinitionProvider("plugin:demo", Source.EXTERNAL,
				Map.of("plugin-enabled", pluginEnabledV2, "plugin-disabled", pluginDisabled));
		registry.addExternalProvider(pluginProviderV2);

		manager = registerAll(registry, defRegistry, List.of(new InternalCmd(), new PluginCmdEnabled(), new PluginCmdDisabled()));
		assertEquals(2, manager.commands().size(), "Internal + updated plugin");
		assertDescription(manager, "plugA", "commands.plugin-enabled.description");

		// remove plugin provider (simulate unload)
		registry.removeExternalProvider("plugin:demo");
		defRegistry.removeBySource("plugin:demo", Source.EXTERNAL);
		manager = registerAll(registry, defRegistry, List.of(new InternalCmd()));
		assertEquals(1, manager.commands().size(), "Only internal after plugin unload");
		assertFalse(defRegistry.get("plugin-enabled").isPresent());

		// reload plugin with updated defs: disable previous, enable new command
		CommandDefinition pluginUpdated = def(true, List.of("plugC"));
		TestDefinitionProvider pluginProviderV3 = new TestDefinitionProvider("plugin:demo", Source.EXTERNAL,
				Map.of("plugin-enabled", def(false, List.of("plugA")),
						"plugin-updated", pluginUpdated));
		registry.addExternalProvider(pluginProviderV3);
		manager = registerAll(registry, defRegistry, List.of(new InternalCmd(), new PluginCmdEnabled(), new PluginCmdUpdated()));

		assertEquals(2, manager.commands().size(), "Internal + updated plugin command only");
		assertFalse(manager.commands().stream().anyMatch(c -> c.rootComponent().name().equals("plugA")),
				"Disabled command should not be registered");
		assertTrue(manager.commands().stream().anyMatch(c -> c.rootComponent().name().equals("plugC")));
		assertDescription(manager, "plugC", "commands.plugin-updated.description");
	}

	private CommandDefinition def(boolean enabled, List<String> aliases) {
		return CommandDefinition.builder()
				.enabled(enabled)
				.aliases(aliases)
				.usage("{alias}")
				.category(CommandCategory.NONE)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(0), null))
				.build();
	}

	private DefinitionProviderRegistry simpleProvider(DefinitionProvider... providers) {
		return new DefinitionProviderRegistry(new ObjectProvider<>() {
			@NotNull
			@Override
			public DefinitionProvider getObject(@NotNull Object... args) {
				throw new UnsupportedOperationException();
			}

			@Override
			public DefinitionProvider getIfAvailable() {
				return providers.length > 0 ? providers[0] : null;
			}

			@Override
			public DefinitionProvider getIfUnique() {
				return getIfAvailable();
			}

			@NotNull
			@Override
			public DefinitionProvider getObject() {
				return getIfAvailable();
			}

			@NotNull
			@Override
			public Stream<DefinitionProvider> stream() {
				return Arrays.stream(providers);
			}

			@NotNull
			@Override
			public Stream<DefinitionProvider> orderedStream() {
				return stream();
			}
		});
	}

	// Registers the containers on a fresh manager, as a reload does, and keeps the merged definitions.
	private TestCommandManager registerAll(
			DefinitionProviderRegistry providerRegistry,
			CommandDefinitionRegistry defRegistry,
			List<Object> containers
	) {
		TestCommandManager manager = new TestCommandManager();
		CommandDefinitionParser<Object> parser = new CommandDefinitionParser<>(manager);
		Map<String, ProvidedDefinition> merged = providerRegistry.merged();
		Map<String, CommandDefinition> defs = merged.entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().getDefinition()));

		AnnotationCommandRegistrar<Object> registrar =
				new AnnotationCommandRegistrar<>(parser, Object.class, defs::get, _ -> Optional.empty());
		registrar.register(containers.toArray());

		merged.forEach(defRegistry::put);

		return manager;
	}

	private void assertDescription(TestCommandManager manager, String rootAlias, String expected) {
		var command = manager.commands().stream()
				.filter(c -> c.rootComponent().name().equals(rootAlias))
				.findFirst()
				.orElseThrow(() -> new AssertionError("Command " + rootAlias + " not registered"));

		String description = command.commandDescription().description().textDescription();
		assertEquals(expected, description, "Description for " + rootAlias);
	}
}
