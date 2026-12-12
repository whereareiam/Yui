package me.whereareiam.yui.interests.message;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.interests.Interests;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/groups/<group>.yml}: each group's question and its items' names and descriptions, by the
 * ids the files of {@code groups/} give them. Groups have no texts until an installation writes them, since their ids
 * are its own; without a title the page shows the group's id, without an item's name its id, and without a
 * description none.
 *
 * <pre>{@code
 * # messages/en-US/groups/software.yml
 * title: "Which of our software do you use?"
 * description: "Each opens its support channels."
 * items:
 *   yui:
 *     name: "Yui"
 *     description: "A Discord bot with plugins"
 * }</pre>
 */
@RequiredArgsConstructor
public final class GroupTexts {
	/**
	 * The group's id.
	 */
	private final @NotNull String group;

	public @NotNull Message title() {
		return Message.of(prefix() + "title");
	}

	public @NotNull Message description() {
		return Message.of(prefix() + "description");
	}

	public @NotNull Message name(@NotNull String item) {
		return Message.of(prefix() + "items." + item + ".name");
	}

	public @NotNull Message description(@NotNull String item) {
		return Message.of(prefix() + "items." + item + ".description");
	}

	private String prefix() {
		return Interests.ID + ".groups." + group + ".";
	}
}
