package me.whereareiam.yui.common.conversation.held;

import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ThreadConversation;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.ConversationUpkeep;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * A private thread Yui has open for a conversation.
 */
public final class OpenThread extends OpenConversation implements ThreadConversation {
	/**
	 * @param start  what it starts with
	 * @param venue  its thread
	 * @param setup  how it was opened and behaves
	 * @param upkeep what carries out its changes
	 */
	public OpenThread(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep
	) {
		super(start, venue, setup, upkeep);
	}

	@Override
	public @NotNull CompletableFuture<Void> rename(@NotNull String name) {
		return getVenue().rename(name);
	}

	@Override
	public @NotNull Conversation asConversation() {
		return this;
	}
}
