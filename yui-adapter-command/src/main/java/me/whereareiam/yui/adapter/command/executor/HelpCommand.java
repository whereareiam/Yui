package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.HelpMessages;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.api.type.CommandCategory;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * {@code /help [category]}: without a category, every category {@code /help} lists with what it is for, and a menu to
 * pick one; with one, or once picked, the commands of that category with their examples and descriptions. Also what
 * {@link MainCommand} shows.
 */
@Component
@RequiredArgsConstructor
public class HelpCommand {
	private static final String CATEGORY_LISTENER = "command_help_category";
	private static final HelpMessages MESSAGES = new GeneratedCommandMessages().help();
	private static final Words.Categories CATEGORIES = new GeneratedWords().category();

	private final @NotNull CommandService commandService;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	@Definition("help")
	@Command("help [category]")
	public void onCommand(
			@NotNull Interaction interaction,
			@Optional @Argument("category") @Nullable CommandCategory category
	) {
		if (category != null) {
			categoryHelp(interaction.getReplyCallback(), interaction.getFluctlight(), category);
			return;
		}

		globalHelp(interaction.getReplyCallback(), interaction.getFluctlight());
	}

	@ComponentListener(CATEGORY_LISTENER)
	public void onSelectMenu(@NotNull Fluctlight fluctlight, @NotNull StringSelectInteractionEvent event) {
		CommandCategory category = CommandCategory.valueOf(event.getValues().getFirst());
		categoryHelp(event, fluctlight, category);
	}

	private void globalHelp(IReplyCallback reply, Fluctlight fluctlight) {
		EmbedBuilder embed = embeds.primary();
		embed.setTitle(texts.resolve(MESSAGES.information().global().title(), fluctlight));
		embed.setDescription(texts.resolve(MESSAGES.information().global().description(), fluctlight));

		for (CommandCategory category : CommandCategory.values()) {
			if (category == CommandCategory.NONE) continue;

			embed.addField(
					texts.resolve(category.title(CATEGORIES), fluctlight),
					texts.resolve(about(category), fluctlight),
					false
			);
		}

		List<SelectOption> options = Arrays.stream(CommandCategory.values())
				.filter(category -> category != CommandCategory.NONE)
				.map(category -> SelectOption.of(
						texts.resolve(category.title(CATEGORIES), fluctlight),
						category.name()
				))
				.toList();

		StringSelectMenu selectMenu = interactions.createStringSelectMenu(CATEGORY_LISTENER)
				.addOptions(options)
				.build();

		reply.replyEmbeds(embed.build())
				.setEphemeral(true)
				.addComponents(ActionRow.of(selectMenu))
				.queue();
	}

	private void categoryHelp(IReplyCallback event, Fluctlight fluctlight, CommandCategory category) {
		EmbedBuilder embed = embeds.primary();

		HelpMessages.Specific specific = MESSAGES.information().specific();
		String categoryName = texts.resolve(category.title(CATEGORIES), fluctlight);
		embed.setTitle(texts.resolve(specific.title(categoryName), fluctlight));
		embed.setDescription(texts.resolve(specific.description(categoryName), fluctlight));

		// Get commands for this category, showing only primary command names (first alias)
		for (Map.Entry<String, CommandDefinition> entry : commandService.getDefinitions().entrySet().stream()
				.filter(e -> e.getValue().getCategory() == category)
				.filter(e -> !e.getValue().isHide())
				.sorted(Comparator.comparing(e -> {
					List<String> aliases = e.getValue().getAliases();
					return (aliases == null || aliases.isEmpty()) ? "" : aliases.getFirst();
				}))
				.toList()) {

			CommandDefinition def = entry.getValue();
			List<String> aliases = def.getAliases();
			if (aliases == null || aliases.isEmpty()) continue;

			CommandTexts command = commandService.texts(entry.getKey());
			embed.addField(
					texts.resolve(specific.headFormat(aliases.getFirst()), fluctlight),
					texts.resolve(specific.footFormat(command.example(), command.description()), fluctlight),
					false
			);
		}

		if (event instanceof StringSelectInteractionEvent selectEvent) {
			selectEvent.editMessageEmbeds(embed.build()).queue();
			return;
		}

		event.replyEmbeds(embed.build())
				.setEphemeral(true)
				.queue();
	}

	// What a listed category is for; NONE holds the commands help does not list.
	private static Message about(CommandCategory category) {
		return switch (category) {
			case UTILITY -> MESSAGES.category().utility();
			case FUN -> MESSAGES.category().fun();
			case MODERATION -> MESSAGES.category().moderation();
			case ADMINISTRATION -> MESSAGES.category().administration();
			case NONE -> throw new IllegalArgumentException("Help does not list the category NONE");
		};
	}
}
