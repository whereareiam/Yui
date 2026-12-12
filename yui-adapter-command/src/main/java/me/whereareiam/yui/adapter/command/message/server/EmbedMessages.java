package me.whereareiam.yui.adapter.command.message.server;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.embed}: {@code /embed}, which posts or edits a message as Yui; its dialog's texts are Yui's
 * {@code embed.yml}.
 */
public interface EmbedMessages {
	@Default("Post a message as Yui in this channel, or edit one she posted")
	@NotNull Message description();

	@Default("/embed, or /embed https://discord.com/channels/…")
	@NotNull Message example();

	@NotNull Variables variables();

	interface Variables {
		@Default("The link of a message Yui posted, to edit it")
		@NotNull Message message();
	}
}
