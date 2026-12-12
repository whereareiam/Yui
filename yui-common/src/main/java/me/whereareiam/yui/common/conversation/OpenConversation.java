package me.whereareiam.yui.common.conversation;

import lombok.Getter;
import lombok.Value;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.open.ConversationVenue;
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
 * A conversation Yui has open: who is in it with which part, where it is held, and whether its closing is paused.
 * What changes it goes through {@link ConversationUpkeep}, which keeps the ledger and the closing in step.
 */
public final class OpenConversation implements Conversation {
	@Getter
	private final @NotNull String purpose;
	private final Map<Long, ConversationPart> people;
	@Getter
	private final @NotNull Instant openedAt;
	@Getter
	private final @NotNull ConversationVenue venue;
	@Getter
	private final @NotNull ConversationSetup setup;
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
	public OpenConversation(
			@NotNull Start start,
			@NotNull ConversationVenue venue,
			@NotNull ConversationSetup setup,
			@NotNull ConversationUpkeep upkeep
	) {
		this.purpose = start.getPurpose();
		this.people = Collections.synchronizedMap(new LinkedHashMap<>(start.getPeople()));
		this.openedAt = start.getOpenedAt();
		this.closingPaused = start.isClosingPaused();

		this.venue = venue;
		this.setup = setup;
		this.upkeep = upkeep;
	}

	@Override
	public @NotNull Map<Long, ConversationPart> getPeople() {
		synchronized (people) {
			return Map.copyOf(people);
		}
	}

	@Override
	public @NotNull ConversationType getType() {
		return venue.getType();
	}

	@Override
	public @NotNull MessageChannel getChannel() {
		return venue.getChannel();
	}

	@Override
	public @NotNull CompletableFuture<Message> send(@NotNull String content) {
		return getChannel().sendMessage(content).submit();
	}

	@Override
	public @NotNull CompletableFuture<Void> add(long user, @NotNull ConversationPart part) {
		return upkeep.add(this, user, part);
	}

	@Override
	public @NotNull CompletableFuture<Void> remove(long user) {
		return upkeep.remove(this, user);
	}

	@Override
	public void pauseClosing() {
		upkeep.pause(this);
	}

	@Override
	public void resumeClosing() {
		upkeep.resume(this);
	}

	@Override
	public void closeIfQuiet(@NotNull Duration within) {
		upkeep.closeIfQuiet(this, within);
	}

	@Override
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
	 * @return whether anyone of a counted part is in it
	 */
	boolean hasCounted() {
		synchronized (people) {
			return people.values().stream().anyMatch(ConversationPart::isCounted);
		}
	}

	void put(long user, ConversationPart part) {
		people.put(user, part);
	}

	void take(long user) {
		people.remove(user);
	}

	void setClosingPaused(boolean closingPaused) {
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
