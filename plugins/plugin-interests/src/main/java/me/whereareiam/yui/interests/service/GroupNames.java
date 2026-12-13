package me.whereareiam.yui.interests.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.interests.message.GroupTexts;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * The names a member reads for groups and their items, from {@link GroupTexts}, the ids where an installation wrote
 * none.
 */
@Component
@RequiredArgsConstructor
public class GroupNames {
	private final TextService texts;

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
}
