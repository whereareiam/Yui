package me.whereareiam.yui.adapter.command.factory;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.command.Interaction;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandGroupData;
import org.incendo.cloud.discord.slash.DiscordCommand;
import org.incendo.cloud.discord.slash.DiscordOption;
import org.incendo.cloud.discord.slash.DiscordOptionChoice;
import org.incendo.cloud.discord.slash.DiscordOptionType;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * Adds a command's subcommands, groups and arguments to its Discord command, each described in every locale.
 * Mirrors the options of Cloud's StandardJDACommandFactory, with localizations added.
 */
@RequiredArgsConstructor
final class SlashOptions {
	private final @NotNull CommandDescriptions descriptions;

	/**
	 * Adds the options of a command to its Discord command.
	 */
	void addTo(@NotNull SlashCommandData data, @NotNull DiscordCommand<Interaction> command) {
		for (DiscordOption<Interaction> option : command.options()) {
			if (!(option instanceof DiscordOption.SubCommand<Interaction> subCommand)) {
				data.addOptions(option((DiscordOption.Variable<Interaction>) option));
				continue;
			}

			if (option.type().equals(DiscordOptionType.SUB_COMMAND)) {
				data.addSubcommands(subcommand(subCommand));
				continue;
			}

			data.addSubcommandGroups(subcommandGroup(subCommand));
		}
	}

	private SubcommandData subcommand(DiscordOption.SubCommand<Interaction> option) {
		SubcommandData subcommandData = new SubcommandData(option.name(), descriptions.text(option.description()));
		subcommandData.setDescriptionLocalizations(descriptions.localizations(option.description()));

		for (DiscordOption<Interaction> child : option.options()) {
			if (child instanceof DiscordOption.SubCommand)
				throw new IllegalArgumentException(
						"Cannot add subcommand " + child.name() + " as a child of subcommand " + option.name()
				);

			subcommandData.addOptions(option((DiscordOption.Variable<Interaction>) child));
		}

		return subcommandData;
	}

	private SubcommandGroupData subcommandGroup(DiscordOption.SubCommand<Interaction> option) {
		SubcommandGroupData subcommandGroupData = new SubcommandGroupData(option.name(), descriptions.text(option.description()));
		subcommandGroupData.setDescriptionLocalizations(descriptions.localizations(option.description()));

		for (DiscordOption<Interaction> child : option.options()) {
			if (child instanceof DiscordOption.Variable)
				throw new IllegalArgumentException(
						"Cannot add variable option " + child.name() + " as child of group " + option.name()
				);

			subcommandGroupData = subcommandGroupData.addSubcommands(subcommand((DiscordOption.SubCommand<Interaction>) child));
		}

		return subcommandGroupData;
	}

	private OptionData option(DiscordOption.Variable<Interaction> option) {
		OptionData optionData = new OptionData(
				OptionType.fromKey(option.type().value()),
				option.name(),
				descriptions.text(option.description())
		).setRequired(option.required());

		optionData.setDescriptionLocalizations(descriptions.localizations(option.description()));

		if (option.range() != null)
			optionData = optionData.setMinValue(option.range().min().longValue())
					.setMaxValue(option.range().max().longValue());

		if (option.autocomplete()) return optionData.setAutoComplete(true);

		return optionData.addChoices(choices(option.choices()));
	}

	private Collection<Command.Choice> choices(Collection<DiscordOptionChoice<?>> choices) {
		return choices.stream().map(choice -> {
			if (choice.value() instanceof Integer) return new Command.Choice(choice.name(), (int) choice.value());
			if (choice.value() instanceof Double) return new Command.Choice(choice.name(), (double) choice.value());

			return new Command.Choice(choice.name(), choice.value().toString());
		}).collect(Collectors.toList());
	}
}
