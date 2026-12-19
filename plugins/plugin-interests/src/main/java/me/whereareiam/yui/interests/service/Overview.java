package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.message.CommandMessages;
import me.whereareiam.yui.interests.message.GeneratedCommandMessages;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.model.Item;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What {@code /interests} shows first: for each group shown to the member, what they picked in it, an item with a link
 * as a link; and a menu of those groups to change one.
 */
@Component
@RequiredArgsConstructor
public class Overview {
	/**
	 * The path of the menu that picks the group to change.
	 */
	public static final String PATH = "groups";

	private static final CommandMessages MESSAGES = new GeneratedCommandMessages();

	private final InteractionService interactions;
	private final ObjectProvider<Groups> groups;
	private final ItemPicks picks;
	private final GroupNames names;
	private final TextService texts;
	private final Embeds embeds;

	/**
	 * @param member the member, in whose language it is written and whose picks it shows
	 * @param shown  the groups shown to the member, as {@link ItemPicks#shownGroups} found them
	 * @return the member's picks by group
	 */
	public @NotNull MessageEmbed embed(@NotNull Fluctlight member, @NotNull List<String> shown) {
		CommandMessages.Overview text = MESSAGES.interests().overview();
		EmbedBuilder embed = embeds.primary()
				.setTitle(texts.resolve(text.title(), member))
				.setDescription(texts.resolve(text.description(), member));
		Set<String> picked = picks.active(member.getId());
		for (String group : shown) {
			String items = groups.getObject().group(group).map(Group::getItems).orElseThrow().entrySet().stream()
					.filter(item -> picked.contains(item.getKey()))
					.map(item -> link(member, group, item.getKey(), item.getValue()))
					.collect(Collectors.joining(", "));
			embed.addField(names.title(member, group), items.isEmpty() ? texts.resolve(text.none(), member) : items, false);
		}

		return embed.build();
	}

	/**
	 * @param member the member
	 * @param shown  the groups shown to the member
	 * @return the menu of those groups, or none when none is
	 */
	public @NotNull List<ActionRow> rows(@NotNull Fluctlight member, @NotNull List<String> shown) {
		List<SelectOption> options = shown.stream()
				.map(group -> SelectOption.of(names.title(member, group), group))
				.toList();
		if (options.isEmpty()) return List.of();

		return List.of(ActionRow.of(interactions.createStringSelectMenu(PATH, ComponentAttributes.empty())
				.setPlaceholder(texts.resolve(MESSAGES.interests().overview().change(), member))
				.addOptions(options)
				.build()));
	}

	private String link(Fluctlight member, String group, String id, Item item) {
		String name = names.name(member, group, id);

		return item.getLink() == null || item.getLink().isBlank() ? name : "[" + name + "](" + item.getLink() + ")";
	}
}
