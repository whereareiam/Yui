package me.whereareiam.yui.api.type;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.Words;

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
	public Message title(Words.Categories words) {
		return switch (this) {
			case UTILITY -> words.utility();
			case MODERATION -> words.moderation();
			case FUN -> words.fun();
			case ADMINISTRATION -> words.administration();
			case NONE -> words.none();
		};
	}
}
