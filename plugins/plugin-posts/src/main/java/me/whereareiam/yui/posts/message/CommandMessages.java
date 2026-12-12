package me.whereareiam.yui.posts.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/commands.yml}: the texts of {@code /embed} and its dialog.
 */
@Messages("posts.commands")
public interface CommandMessages {
	@NotNull Embed embed();

	interface Embed {
		@Default("Post a message as Yui in this channel, or edit one she posted")
		@NotNull Message description();

		@Default("/embed, or /embed https://discord.com/channels/…")
		@NotNull Message example();

		@NotNull Text text();

		@NotNull Look look();

		@NotNull Confirm confirm();

		@NotNull Problem problem();
	}

	interface Text {
		@Default("Text")
		@NotNull Message title();

		@Default("Write the message's title and text with **Fill in**. The text is needed; the title is not.")
		@NotNull Message description();

		@Default("Title")
		@NotNull Message titleField();

		@Default("Text")
		@NotNull Message textField();
	}

	interface Look {
		@Default("Look")
		@NotNull Message title();

		@Default("Pick a style from the menu, and add an image link with **Fill in** if you like.")
		@NotNull Message description();

		@Default("Image link")
		@NotNull Message imageField();

		@NotNull Styles styles();
	}

	/**
	 * The names of the styles of {@code style/embeds.yml}, as the menu lists them.
	 */
	interface Styles {
		@Default("Primary")
		@NotNull Message primary();

		@Default("Secondary")
		@NotNull Message secondary();

		@Default("Success")
		@NotNull Message success();

		@Default("Warning")
		@NotNull Message warning();

		@Default("Error")
		@NotNull Message error();

		@Default("Info")
		@NotNull Message info();
	}

	interface Confirm {
		@Default("Post in #{channel}")
		@NotNull Message post(@NotNull String channel);

		@Default("Save the changes")
		@NotNull Message save();

		@Default("Posted in {channel}.")
		@NotNull Message posted(@NotNull String channel);

		@Default("Saved: {link}")
		@NotNull Message saved(@NotNull String link);
	}

	interface Problem {
		@Default("That is not a link to a message of this server.")
		@NotNull Message link();

		@Default("Yui can edit only messages she posted.")
		@NotNull Message foreign();

		@Default("Yui cannot see that channel or message any more.")
		@NotNull Message gone();
	}
}
