package me.whereareiam.yui.api.panel;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Posts a one-off message as Yui, or edits one she posted, through a dialog only the user sees: the title and text,
 * then a style and an image link, then a preview with the button that posts or saves. Such a message is not kept as a
 * panel. {@code /embed} opens it.
 *
 * <pre>{@code
 * composer.compose(interaction.getReplyCallback(), interaction.getFluctlight(), link);
 * }</pre>
 */
public interface EmbedComposer {
	/**
	 * Opens the dialog for a new message in the interaction's channel, or, given the link of a message Yui posted in
	 * this server, for that message. A link that names no such message is answered in a reply only the user sees.
	 *
	 * @param interaction the command that asks, not answered yet
	 * @param user        who asks
	 * @param link        the link of the message to edit, {@code null} or blank for a new one
	 */
	void compose(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @Nullable String link);
}
