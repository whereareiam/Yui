package me.whereareiam.yui.api.conversation;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * A conversation in a private thread under a channel. Its people and the staff's members are let in as members of the
 * thread; closing it archives and locks the thread, and {@link ConversationService#reopen} opens it again.
 */
public non-sealed interface ThreadConversation extends Conversation {
	/**
	 * Gives its thread another name. Only a name that differs goes to Discord, which allows a channel few renames.
	 *
	 * @param name the name
	 * @return completes once the thread has the name
	 */
	@NotNull CompletableFuture<Void> rename(@NotNull String name);
}
