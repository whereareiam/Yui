package me.whereareiam.yui.adapter.command.factory;

import io.leangen.geantyref.TypeToken;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightParser;
import me.whereareiam.yui.adapter.command.permission.CommandDefaultPermissions;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import net.dv8tion.jda.api.interactions.InteractionContextType;
import net.dv8tion.jda.api.interactions.commands.DefaultMemberPermissions;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.incendo.cloud.CommandTree;
import org.incendo.cloud.discord.jda6.JDACommandFactory;
import org.incendo.cloud.discord.jda6.JDAOptionType;
import org.incendo.cloud.discord.jda6.JDAParser;
import org.incendo.cloud.discord.slash.CommandScope;
import org.incendo.cloud.discord.slash.CommandScopePredicate;
import org.incendo.cloud.discord.slash.DiscordCommand;
import org.incendo.cloud.discord.slash.DiscordCommandFactory;
import org.incendo.cloud.discord.slash.DiscordPermission;
import org.incendo.cloud.discord.slash.NodeProcessor;
import org.incendo.cloud.discord.slash.OptionRegistry;
import org.incendo.cloud.discord.slash.StandardDiscordCommandFactory;
import org.incendo.cloud.discord.slash.StandardOptionRegistry;
import org.incendo.cloud.internal.CommandNode;
import org.incendo.cloud.parser.ParserDescriptor;
import org.incendo.cloud.permission.Permission;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Custom JDA command factory that adds multilanguage support for Discord commands.
 * <p>
 * Wraps Cloud's standard implementation and adds localization support from CommandDefinition
 * from the texts its descriptions name. {@link SlashOptions} builds the options of a command,
 * {@link CommandDescriptions} its texts and {@link PathDefinitions} finds its definition.
 */
public final class YuiJDACommandFactory implements JDACommandFactory<Interaction> {
	private final CommandTree<Interaction> commandTree;
	private final CommandDefinitionRegistry definitionRegistry;
	private final DiscordCommandFactory<Interaction> discordCommandFactory;
	private final NodeProcessor<Interaction> nodeProcessor;
	private final CommandDefaultPermissions defaultPermissions;
	private final CommandDescriptions descriptions;
	private final SlashOptions options;

	private CommandScopePredicate<Interaction> commandScopePredicate = CommandScopePredicate.alwaysTrue();

	public YuiJDACommandFactory(
			@NotNull CommandTree<Interaction> commandTree,
			@NotNull CommandDefinitionRegistry definitionRegistry,
			@NotNull FluctlightParser fluctlightParser,
			@NotNull CommandDefaultPermissions defaultPermissions,
			@NotNull TextService texts
	) {
		this.commandTree = Objects.requireNonNull(commandTree, "commandTree");
		this.defaultPermissions = Objects.requireNonNull(defaultPermissions, "defaultPermissions");
		this.descriptions = new CommandDescriptions(Objects.requireNonNull(texts, "texts"));
		this.options = new SlashOptions(descriptions);
		this.definitionRegistry = Objects.requireNonNull(definitionRegistry, "definitionRegistry");

		// Reuse Cloud's standard option registry setup
		OptionRegistry<Interaction> optionRegistry = new StandardOptionRegistry<>();
		optionRegistry
				// Map Fluctlight arguments to Discord USER option (keep default USER->User mapping too)
				.registerMapping(JDAOptionType.USER, ParserDescriptor.of(fluctlightParser, Fluctlight.class))
				.registerMapping(JDAOptionType.USER, JDAParser.userParser())
				.registerMapping(JDAOptionType.CHANNEL, JDAParser.channelParser())
				.registerMapping(JDAOptionType.ROLE, JDAParser.roleParser())
				.registerMapping(JDAOptionType.MENTIONABLE, JDAParser.mentionableParser())
				.registerMapping(JDAOptionType.ATTACHMENT, JDAParser.attachmentParser());

		this.discordCommandFactory = new StandardDiscordCommandFactory<>(optionRegistry);
		this.nodeProcessor = new NodeProcessor<>(this.commandTree);
	}

	@Override
	public void commandScopePredicate(@NotNull CommandScopePredicate<Interaction> predicate) {
		this.commandScopePredicate = Objects.requireNonNull(predicate, "predicate");
	}

	@Override
	@SuppressWarnings("unchecked")
	public @NotNull Collection<@NotNull CommandData> createCommands(@NotNull CommandScope<Interaction> scope) {
		this.nodeProcessor.prepareTree();

		List<CommandData> commands = new ArrayList<>();
		for (CommandNode<Interaction> rootNode : this.commandTree.rootNodes()) {
			CommandScope<Interaction> rootScope = (CommandScope<Interaction>) rootNode.nodeMeta().get(NodeProcessor.NODE_META_SCOPE);

			if (!rootScope.overlaps(scope)) continue;
			if (!this.commandScopePredicate.test(rootNode, scope)) continue;

			commands.add(slashCommand(rootNode, rootScope));
		}

		return commands;
	}

	// The Discord command of one root node, described in every locale and asking for the permissions it needs.
	private SlashCommandData slashCommand(CommandNode<Interaction> rootNode, CommandScope<Interaction> rootScope) {
		DiscordCommand<Interaction> command = this.discordCommandFactory.create(rootNode);
		CommandDefinition definition = PathDefinitions.of(rootNode, definitionRegistry).at(List.of(command.name()));
		SlashCommandData data = Commands.slash(command.name(), descriptions.text(command.description()));
		if (definition != null)
			defaultPermissions.of(definition)
					.ifPresent(permissions -> data.setDefaultPermissions(DefaultMemberPermissions.enabledFor(permissions)));

		options.addTo(data, command);
		applyAccessPermission(data, rootNode);

		if (rootScope instanceof CommandScope.Guilds) data.setContexts(InteractionContextType.GUILD);

		// Descriptions are keys of texts, set in every locale they have
		data.setDescriptionLocalizations(descriptions.localizations(command.description()));

		return data;
	}

	// The Discord permission Cloud's access meta of the root command names for its sender type.
	private void applyAccessPermission(SlashCommandData data, CommandNode<Interaction> rootNode) {
		if (rootNode.command() == null) return;

		Map<Type, Permission> accessMap = rootNode.nodeMeta().getOrNull(CommandNode.META_KEY_ACCESS);
		Type senderType = rootNode.command().senderType().map(TypeToken::getType).orElse(null);
		if (accessMap == null || senderType == null) return;

		if (accessMap.get(senderType) instanceof DiscordPermission permission)
			data.setDefaultPermissions(DefaultMemberPermissions.enabledFor(permission.permission()));
	}
}
