package me.whereareiam.yui.common.conversation.held;

import lombok.Getter;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.ConversationUpkeep;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * A channel or voice conversation, whose channel Authority keeps open to its people, its staff and the entries its code
 * gave; its people and staff get the level of its kind.
 */
public abstract sealed class KeptConversation extends OpenConversation permits OpenChannel, OpenVoice {
	@Getter
	private volatile @NotNull List<AccessEntry> access;

	KeptConversation(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep,
			@NotNull List<AccessEntry> access
	) {
		super(start, venue, setup, upkeep);
		this.access = List.copyOf(access);
	}

	/**
	 * @return what its people and staff may do in its channel
	 */
	public abstract @NotNull AccessLevel level();

	/**
	 * @param name the channel's name
	 * @return completes once it has it
	 */
	public @NotNull CompletableFuture<Void> rename(@NotNull String name) {
		return getVenue().rename(name);
	}

	/**
	 * @param entries the entries its code lets in from now on
	 * @return completes once Authority keeps the channel with them
	 */
	public @NotNull CompletableFuture<Void> access(@NotNull List<AccessEntry> entries) {
		return getUpkeep().access(this, entries);
	}

	/**
	 * @param access the entries its channel is kept with now
	 */
	public void setAccess(@NotNull List<AccessEntry> access) {
		this.access = List.copyOf(access);
	}
}
