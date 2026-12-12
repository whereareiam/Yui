package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.authority.AccessEntry;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * A conversation in a temporary text channel. Authority keeps the channel open to its people, its staff and whoever its
 * {@linkplain #getAccess() access} names; closing it deletes the channel.
 */
public non-sealed interface ChannelConversation extends Conversation {
	/**
	 * Gives its channel another name. Only a name that differs goes to Discord, which allows a channel few renames.
	 *
	 * @param name the name
	 * @return completes once the channel has the name
	 */
	@NotNull CompletableFuture<Void> rename(@NotNull String name);

	/**
	 * @return the entries the code that opened it lets in besides its people and staff
	 */
	@NotNull List<AccessEntry> getAccess();

	/**
	 * Lets in whom the entries name, in place of the entries it was opened with or given before; its people and staff
	 * stay let in. Whoever no longer passes loses access at once.
	 *
	 * @param entries the entries, as in {@link me.whereareiam.yui.api.conversation.config.ChannelOptions#getAccess()}
	 * @return completes once Authority keeps the channel with them, or failed with a
	 * {@link me.whereareiam.conditia.exception.ConditionException} when an entry names an unknown condition
	 */
	@NotNull CompletableFuture<Void> access(@NotNull List<AccessEntry> entries);
}
