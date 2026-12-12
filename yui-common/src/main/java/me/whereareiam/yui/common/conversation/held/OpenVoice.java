package me.whereareiam.yui.common.conversation.held;

import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.ConversationUpkeep;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * A temporary voice channel Yui has open for a conversation; its people and staff may join it, and whoever is in it is
 * present.
 */
public final class OpenVoice extends KeptConversation implements VoiceConversation {
	OpenVoice(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep
	) {
		super(start, venue, setup, upkeep, setup.getPlacement().getVoice().getAccess());
	}

	@Override
	public @NotNull AccessLevel level() {
		return AccessLevel.VOICE;
	}

	@Override
	public @NotNull Set<Long> getPresent() {
		return getVenue().present();
	}

	@Override
	public @NotNull CompletableFuture<Void> limitUsers(int limit) {
		return getVenue().limitUsers(limit);
	}

	@Override
	public @NotNull Conversation asConversation() {
		return this;
	}
}
