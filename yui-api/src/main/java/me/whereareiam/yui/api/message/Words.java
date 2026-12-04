package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/words.yml}: the small words of buttons and lists, shared by Yui and its plugins.
 */
@Messages("words")
public interface Words {
	@Default("Cancel")
	@NotNull Message cancel();

	@Default("Continue")
	@NotNull Message proceed();

	@Default("Confirm")
	@NotNull Message confirm();

	@Default("Edit")
	@NotNull Message edit();

	@Default("Back")
	@NotNull Message back();

	@Default("Next")
	@NotNull Message next();

	@Default("Yes")
	@NotNull Message yes();

	@Default("No")
	@NotNull Message no();

	@NotNull Categories category();

	/**
	 * The names of the command categories {@code /help} lists.
	 */
	interface Categories {
		@Default("🛠️ Utility")
		@NotNull Message utility();

		@Default("🎮 Fun")
		@NotNull Message fun();

		@Default("🛡️ Moderation")
		@NotNull Message moderation();

		@Default("⚙️ Administration")
		@NotNull Message administration();

		@Default("📌 None")
		@NotNull Message none();
	}
}
