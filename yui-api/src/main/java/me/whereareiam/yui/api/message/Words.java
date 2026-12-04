package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/words.yml}: the small words of buttons and lists, shared by Yui and its plugins.
 */
@Messages("words")
public interface Words {
	@Default("Cancel")
	Message cancel();

	@Default("Continue")
	Message proceed();

	@Default("Confirm")
	Message confirm();

	@Default("Edit")
	Message edit();

	@Default("Back")
	Message back();

	@Default("Next")
	Message next();

	@Default("Yes")
	Message yes();

	@Default("No")
	Message no();

	Categories category();

	/**
	 * The names of the command categories {@code /help} lists.
	 */
	interface Categories {
		@Default("🛠️ Utility")
		Message utility();

		@Default("🎮 Fun")
		Message fun();

		@Default("🛡️ Moderation")
		Message moderation();

		@Default("⚙️ Administration")
		Message administration();

		@Default("📌 None")
		Message none();
	}
}
