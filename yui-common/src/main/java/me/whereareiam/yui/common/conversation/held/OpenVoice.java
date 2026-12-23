package me.whereareiam.yui.common.conversation.held;

import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.ConversationUpkeep;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.SequencedSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * A temporary voice channel Yui has open for a conversation; its people and staff may join it, and whoever is in it is
 * present, in the order they came. Who is in it is Discord's to say; the order is what Yui saw of members coming and
 * going, so those already in it when Yui took it up after a restart come after the others.
 */
public final class OpenVoice extends KeptConversation implements VoiceConversation {
	private final SequencedSet<Long> arrivals = new LinkedHashSet<>();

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
	public synchronized @NotNull SequencedSet<Long> getPresent() {
		Set<Long> present = getVenue().present();
		SequencedSet<Long> ordered = new LinkedHashSet<>();
		arrivals.stream().filter(present::contains).forEach(ordered::add);
		ordered.addAll(present);

		return Collections.unmodifiableSequencedSet(ordered);
	}

	/**
	 * A member came into its voice channel, after everyone in it.
	 *
	 * @param member the member, by user id
	 */
	public synchronized void arrived(long member) {
		arrivals.remove(member);
		arrivals.add(member);
	}

	/**
	 * A member went out of its voice channel.
	 *
	 * @param member the member, by user id
	 */
	public synchronized void departed(long member) {
		arrivals.remove(member);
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
