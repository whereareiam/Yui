package me.whereareiam.yui.common.conversation.held;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Value;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.ConversationUpkeep;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * A conversation Yui has open: who is in it with which part, where it is held, and whether its closing is paused. Each
 * type of conversation is a kind of its own, which is the API's conversation of that type; what changes it goes through
 * {@link ConversationUpkeep}, which keeps the ledger and the closing in step.
 */
public abstract sealed class OpenConversation permits OpenDm, OpenThread, KeptConversation {
	private final @NotNull Start start;
	private final Map<Long, ConversationPart> people;
	@Getter
	private final @NotNull ConversationVenue venue;
	@Getter
	private final @NotNull ConversationSetup setup;
	@Getter(AccessLevel.PROTECTED)
	private final @NotNull ConversationUpkeep upkeep;
	@Getter
	private volatile boolean closingPaused;
	@Getter
	private volatile boolean open = true;

	/**
	 * @param start  what it starts with
	 * @param venue  where it is held
	 * @param setup  how it was opened and behaves
	 * @param upkeep what carries out its changes
	 */
	protected OpenConversation(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep
	) {
		this.start = start;
		this.people = Collections.synchronizedMap(new LinkedHashMap<>(start.getPeople()));
		this.closingPaused = start.isClosingPaused();

		this.venue = venue;
		this.setup = setup;
		this.upkeep = upkeep;
	}

	public @NotNull String getPurpose() {
		return start.getPurpose();
	}

	/**
	 * @return when it opened
	 */
	public @NotNull Instant getOpenedAt() {
		return start.getOpenedAt();
	}

	public @NotNull Map<Long, ConversationPart> getPeople() {
		synchronized (people) {
			return Map.copyOf(people);
		}
	}

	public @NotNull ConversationType getType() {
		return venue.getType();
	}

	public @NotNull MessageChannel getChannel() {
		return venue.getChannel();
	}

	public @NotNull CompletableFuture<Message> send(@NotNull String content) {
		return getChannel().sendMessage(content).submit();
	}

	public @NotNull CompletableFuture<Void> add(long user, @NotNull ConversationPart part) {
		return upkeep.add(this, user, part);
	}

	public @NotNull CompletableFuture<Void> remove(long user) {
		return upkeep.remove(this, user);
	}

	public void pauseClosing() {
		upkeep.pause(this);
	}

	public void resumeClosing() {
		upkeep.resume(this);
	}

	public void closeIfQuiet(@NotNull Duration within) {
		upkeep.closeIfQuiet(this, within);
	}

	public void touch() {
		upkeep.touch(this);
	}

	/**
	 * Marks it closed and closes its channel the way its type does. Only the first call closes.
	 *
	 * @return completes once the channel is closed
	 */
	public synchronized @NotNull CompletableFuture<Void> shut() {
		if (!open) return CompletableFuture.completedFuture(null);

		open = false;
		return venue.getClosing().get();
	}

	/**
	 * @return what it is in the API: the conversation of its type
	 */
	public abstract @NotNull Conversation asConversation();

	/**
	 * Opens the kind of conversation its venue holds.
	 *
	 * @param start  what it starts with
	 * @param venue  where it is held
	 * @param setup  how it was opened and behaves
	 * @param upkeep what carries out its changes
	 * @return the conversation
	 */
	public static @NotNull OpenConversation of(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep
	) {
		return switch (venue.getType()) {
			case DIRECT -> new OpenDm(start, venue, setup, upkeep);
			case THREAD -> new OpenThread(start, venue, setup, upkeep);
			case CHANNEL -> new OpenChannel(start, venue, setup, upkeep);
			case VOICE -> new OpenVoice(start, venue, setup, upkeep);
		};
	}

	/**
	 * @return whether anyone of a counted part is in it
	 */
	public boolean hasCounted() {
		synchronized (people) {
			return people.values().stream().anyMatch(ConversationPart::isCounted);
		}
	}

	public void put(long user, @NotNull ConversationPart part) {
		people.put(user, part);
	}

	public void take(long user) {
		people.remove(user);
	}

	public void setClosingPaused(boolean closingPaused) {
		this.closingPaused = closingPaused;
	}

	/**
	 * What a conversation starts with, new or taken up after a restart.
	 */
	@Value
	public static class Start {
		/**
		 * What it is for.
		 */
		@NotNull String purpose;

		/**
		 * Everyone in it, by user id, with their part.
		 */
		@NotNull Map<Long, ConversationPart> people;

		/**
		 * When it opened.
		 */
		@NotNull Instant openedAt;

		/**
		 * Whether its closing on its own is paused.
		 */
		boolean closingPaused;
	}
}
