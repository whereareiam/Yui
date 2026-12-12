package me.whereareiam.yui.api.dialog;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;

/**
 * Opens {@link Dialog}s and asks {@link Confirmation}s.
 */
public interface DialogService {
	/**
	 * Opens a dialog on its first page, in a reply to an interaction that only its user sees. The interaction is
	 * answered by it, so it must not be answered or deferred before.
	 *
	 * <pre>{@code
	 * @Command("embed post")
	 * public void onPost(Interaction interaction) {
	 *     dialogs.open(interaction.getReplyCallback(), interaction.getFluctlight(), new EmbedDialog(channel));
	 * }
	 * }</pre>
	 *
	 * @param interaction the command or click that opens it
	 * @param user        the user it asks, who alone may use it
	 * @param dialog      the dialog
	 * @param <S>         its state
	 */
	<S> void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Dialog<S> dialog);

	/**
	 * Asks a confirmation, in a reply to an interaction that only its user sees and only they may use. The
	 * interaction is answered by it, so it must not be answered or deferred before.
	 *
	 * <pre>{@code
	 * @Command("reload")
	 * public void onReload(Interaction interaction) {
	 *     dialogs.confirm(interaction.getReplyCallback(), interaction.getFluctlight(), confirmation(interaction.getFluctlight()));
	 * }
	 * }</pre>
	 *
	 * @param interaction  the command or click that asks it
	 * @param user         the user it asks, who alone may answer
	 * @param confirmation the confirmation
	 */
	void confirm(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Confirmation confirmation);
}
