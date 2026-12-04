package me.whereareiam.yui.api.type;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.Words;
import org.jetbrains.annotations.NotNull;

/**
 * The section of {@code /help} a command is listed in, as a command's definition in {@code commands.yml} names it;
 * {@link #NONE} keeps a command out of the list. Its name for members comes from {@link Words.Categories}.
 */
public enum CommandCategory {
	/**
	 * Category for commands that are used for utility purposes.
	 */
	UTILITY,

	/**
	 * Category for commands that are used for moderation purposes.
	 */
	MODERATION,

	/**
	 * Category for commands that are used for fun purposes.
	 */
	FUN,

	/**
	 * Category for commands that are used for music purposes.
	 */
	ADMINISTRATION,

	/**
	 * Category for commands that shouldn't be shown in the help menu.
	 */
	NONE;

	/**
	 * @param words Yui's small words
	 * @return the category's name in {@code /help}
	 */
	public @NotNull Message title(@NotNull Words.Categories words) {
		return switch (this) {
			case UTILITY -> words.utility();
			case MODERATION -> words.moderation();
			case FUN -> words.fun();
			case ADMINISTRATION -> words.administration();
			case NONE -> words.none();
		};
	}
}
