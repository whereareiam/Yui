package me.whereareiam.yui.common.conversation.held;

import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.DmConversation;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.ConversationUpkeep;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import org.jetbrains.annotations.NotNull;

/**
 * A direct message Yui has open with one member.
 */
public final class OpenDm extends OpenConversation implements DmConversation {
	OpenDm(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep
	) {
		super(start, venue, setup, upkeep);
	}

	@Override
	public @NotNull Conversation asConversation() {
		return this;
	}
}
