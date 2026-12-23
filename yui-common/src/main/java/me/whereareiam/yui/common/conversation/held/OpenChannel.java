package me.whereareiam.yui.common.conversation.held;

import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.conversation.ChannelConversation;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.ConversationUpkeep;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import org.jetbrains.annotations.NotNull;

/**
 * A temporary text channel Yui has open for a conversation; its people and staff may write in it.
 */
public final class OpenChannel extends KeptConversation implements ChannelConversation {
	OpenChannel(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep
	) {
		super(start, venue, setup, upkeep, setup.getPlacement().getChannel().getAccess());
	}

	@Override
	public @NotNull AccessLevel level() {
		return AccessLevel.WRITE;
	}

	@Override
	public @NotNull Conversation asConversation() {
		return this;
	}
}
