package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.authority.AccessEntry;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.SequencedSet;
import java.util.concurrent.CompletableFuture;

/**
 * A conversation in a temporary voice channel, with its text chat. Authority keeps the channel open to its people, its
 * staff and whoever its {@linkplain #getAccess() access} names; whoever of them is in the channel is
 * {@linkplain #getPresent() present}, whether a person of it or not. It closes once its channel stood empty for
 * {@code empty} of its voice group, and closing it deletes the channel.
 *
 * <pre>{@code
 * room.access(List.of());   // locked: only its people and staff
 * room.limitUsers(room.getPresent().size());
 * }</pre>
 */
public non-sealed interface VoiceConversation extends Conversation {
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
	 * @param entries the entries, as in {@link me.whereareiam.yui.api.conversation.config.VoiceOptions#getAccess()}
	 * @return completes once Authority keeps the channel with them, or failed with a
	 * {@link me.whereareiam.conditia.exception.ConditionException} when an entry names an unknown condition
	 */
	@NotNull CompletableFuture<Void> access(@NotNull List<AccessEntry> entries);

	/**
	 * Who is in its voice channel now, by user id, bots left out: its people and anyone else its access lets in, in the
	 * order they came, the one in it longest first. Those already in it when Yui took it up after a restart come after
	 * the others, in no particular order.
	 * {@link me.whereareiam.yui.api.event.conversation.ConversationVoiceJoinedEvent} and
	 * {@link me.whereareiam.yui.api.event.conversation.ConversationVoiceLeftEvent} tell when it changes.
	 *
	 * @return who is present
	 */
	@NotNull SequencedSet<Long> getPresent();

	/**
	 * Changes the most members its channel takes at once. Only a limit that differs goes to Discord.
	 *
	 * @param limit 1 to 99, or 0 for no limit
	 * @return completes once the channel has the limit, or failed with an {@link IllegalArgumentException} for a limit
	 * out of range
	 */
	@NotNull CompletableFuture<Void> limitUsers(int limit);
}
