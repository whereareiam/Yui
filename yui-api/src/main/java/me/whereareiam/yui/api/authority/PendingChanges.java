package me.whereareiam.yui.api.authority;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;

/**
 * The changes to Discord that wait for an operator: deleting a channel or category Yui made that left
 * {@code channels.yml}, and taking access from more members of a channel at once than the file allows. Each is confirmed,
 * declined (Yui leaves it as it is and no longer keeps it), or left for later.
 */
public interface PendingChanges {
	/**
	 * Shows the waiting changes one by one in a dialog only the user sees, to confirm, decline or leave each; a user the
	 * file's {@code confirmers} do not let in, or an empty queue, gets a reply saying so.
	 *
	 * @param interaction the command or click that asks, not answered yet
	 * @param user        who asks
	 */
	void review(@NotNull IReplyCallback interaction, @NotNull Fluctlight user);
}
