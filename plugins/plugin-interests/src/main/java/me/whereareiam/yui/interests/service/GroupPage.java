package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.interests.message.GeneratedJourneyMessages;
import me.whereareiam.yui.interests.message.GroupTexts;
import me.whereareiam.yui.interests.message.JourneyMessages;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * A group's page, the same in onboarding and in {@code /interests}: the group's question in the member's language, and
 * its items as a menu with the member's picks chosen. What goes under the menu is the caller's.
 */
@Component
@RequiredArgsConstructor
public class GroupPage {
	/**
	 * The group a page's components are about.
	 */
	public static final Key<String> GROUP = Key.of("interests.group", String.class);

	private static final int DESCRIPTION = 100;
	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();

	private final InteractionService interactions;
	private final ObjectProvider<Groups> groups;
	private final ItemPicks picks;
	private final TextService texts;
	private final Embeds embeds;

	/**
	 * @param member the member, in whose language it is written
	 * @param group  the group's id
	 * @return what the page asks; with the least the member must pick when they picked fewer
	 */
	public @NotNull MessageEmbed embed(@NotNull Fluctlight member, @NotNull String group) {
		GroupTexts text = new GroupTexts(group);
		String description = texts.has(text.description()) ? texts.resolve(text.description(), member) : "";
		int least = groups.getObject().group(group).map(Group::getMin).orElse(0);
		if (!complete(member.getId(), group))
			description = (description + "\n\n" + texts.resolve(MESSAGES.page().least(String.valueOf(least)), member)).strip();

		return embeds.primary().setTitle(title(member, group)).setDescription(description).build();
	}

	/**
	 * @param member     the member, whose picks it shows
	 * @param group      the group's id
	 * @param path       the menu's path
	 * @param attributes what the menu carries to its handler, the group added
	 * @return the group's items as a menu, any number up to what the group allows
	 */
	public @NotNull StringSelectMenu menu(
			@NotNull Fluctlight member,
			@NotNull String group,
			@NotNull String path,
			@NotNull ComponentAttributes attributes
	) {
		Group offered = groups.getObject().group(group).orElseThrow();
		Set<String> picked = picks.picked(member.getId());
		List<SelectOption> options = offered.getItems().keySet().stream()
				.map(item -> option(member, group, item, picked.contains(item)))
				.toList();

		return interactions.createStringSelectMenu(path, attributes.with(GROUP, group))
				.setPlaceholder(texts.resolve(MESSAGES.page().placeholder(), member))
				.setMinValues(0)
				.setMaxValues(Math.max(1, offered.most()))
				.addOptions(options)
				.build();
	}

	/**
	 * @return whether the member picked as many items of the group as it asks for at least
	 */
	public boolean complete(long member, @NotNull String group) {
		Group offered = groups.getObject().group(group).orElse(null);
		if (offered == null) return true;

		Set<String> picked = picks.picked(member);

		return offered.getItems().keySet().stream().filter(picked::contains).count() >= offered.getMin();
	}

	/**
	 * @return the group's title in the member's language, or its id without one
	 */
	public @NotNull String title(@NotNull Fluctlight member, @NotNull String group) {
		Message title = new GroupTexts(group).title();

		return texts.has(title) ? texts.resolve(title, member) : group;
	}

	/**
	 * @return the item's name in the member's language, or its id without one
	 */
	public @NotNull String name(@NotNull Fluctlight member, @NotNull String group, @NotNull String item) {
		Message name = new GroupTexts(group).name(item);

		return texts.has(name) ? texts.resolve(name, member) : item;
	}

	private SelectOption option(Fluctlight member, String group, String item, boolean picked) {
		SelectOption option = SelectOption.of(name(member, group, item), item).withDefault(picked);
		Message description = new GroupTexts(group).description(item);
		if (!texts.has(description)) return option;

		String line = texts.resolve(description, member);
		if (line.isBlank()) return option;

		return option.withDescription(line.length() > DESCRIPTION ? line.substring(0, DESCRIPTION) : line);
	}
}
