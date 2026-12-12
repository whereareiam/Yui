package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Conversations without Discord threads: each opens as a thread on the channel the test gives, and stays open until it
 * is closed or nobody it is for is left in it. {@link #refuseOpening()} makes every later one fail to open, as when
 * Discord refuses the thread; {@link #reopen} holds a new one the same way, and a rename changes nothing. Nothing is
 * kept over a restart, so {@link #resume} takes up nothing, and nothing closes on its own, so closing on quiet is not
 * counted.
 */
public final class InMemoryConversationService implements ConversationService {
	private final MessageChannel channel;
	private final List<Held> conversations = new ArrayList<>();
	private boolean refusing;

	/**
	 * @param channel the channel every conversation is held in
	 */
	public InMemoryConversationService(@NotNull MessageChannel channel) {
		this.channel = channel;
	}

	@Override
	public @NotNull CompletableFuture<Conversation> open(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationOptions options
	) {
		if (refusing) return CompletableFuture.failedFuture(new IllegalStateException("No conversation opens"));

		return CompletableFuture.completedFuture(hold(purpose, people));
	}

	@Override
	public @NotNull CompletableFuture<List<Conversation>> resume(
			@NotNull String purpose,
			@NotNull Function<ConversationPersistence.Stored, ConversationOptions> options
	) {
		return CompletableFuture.completedFuture(List.of());
	}

	@Override
	public @NotNull CompletableFuture<ThreadConversation> reopen(
			@NotNull String purpose,
			@NotNull ThreadChannel thread,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationOptions options
	) {
		if (refusing) return CompletableFuture.failedFuture(new IllegalStateException("No conversation opens"));

		return CompletableFuture.completedFuture(hold(purpose, people));
	}

	@Override
	public @NotNull Optional<Conversation> find(long member, @NotNull String purpose) {
		return conversations.stream()
				.filter(conversation -> conversation.open && conversation.purpose.equals(purpose))
				.filter(conversation -> conversation.partOf(member).map(ConversationPart::isCounted).orElse(false))
				.map(Conversation.class::cast)
				.findFirst();
	}

	@Override
	public @NotNull Optional<Conversation> findByChannel(long channel) {
		return conversations.stream()
				.filter(conversation -> conversation.open && this.channel.getIdLong() == channel)
				.map(Conversation.class::cast)
				.findFirst();
	}

	@Override
	public @NotNull CompletableFuture<Void> close(@NotNull Conversation conversation) {
		conversations.stream().filter(held -> held == conversation).forEach(held -> held.open = false);

		return CompletableFuture.completedFuture(null);
	}

	private Held hold(String purpose, Map<Long, ConversationPart> people) {
		Held conversation = new Held(purpose, people);
		conversations.add(conversation);

		return conversation;
	}

	/**
	 * Makes every conversation opened from now on fail to open.
	 */
	public void refuseOpening() {
		refusing = true;
	}

	private final class Held implements ThreadConversation {
		private final String purpose;
		private final Map<Long, ConversationPart> people;
		private boolean paused;
		private boolean open = true;

		private Held(String purpose, Map<Long, ConversationPart> people) {
			this.purpose = purpose;
			this.people = new LinkedHashMap<>(people);
		}

		@Override
		public @NotNull String getPurpose() {
			return purpose;
		}

		@Override
		public @NotNull Map<Long, ConversationPart> getPeople() {
			return Map.copyOf(people);
		}

		@Override
		public @NotNull ConversationType getType() {
			return ConversationType.THREAD;
		}

		@Override
		public @NotNull MessageChannel getChannel() {
			return channel;
		}

		@Override
		public @NotNull CompletableFuture<Message> send(@NotNull String content) {
			return channel.sendMessage(content).submit();
		}

		@Override
		public @NotNull CompletableFuture<Void> add(long user, @NotNull ConversationPart part) {
			people.put(user, part);
			return CompletableFuture.completedFuture(null);
		}

		@Override
		public @NotNull CompletableFuture<Void> remove(long user) {
			people.remove(user);
			if (people.values().stream().noneMatch(ConversationPart::isCounted)) open = false;

			return CompletableFuture.completedFuture(null);
		}

		@Override
		public @NotNull CompletableFuture<Void> rename(@NotNull String name) {
			return CompletableFuture.completedFuture(null);
		}

		@Override
		public void pauseClosing() {
			paused = true;
		}

		@Override
		public void resumeClosing() {
			paused = false;
		}

		@Override
		public boolean isClosingPaused() {
			return paused;
		}

		@Override
		public void closeIfQuiet(@NotNull Duration within) {
		}

		@Override
		public void touch() {
		}

		@Override
		public boolean isOpen() {
			return open;
		}
	}
}
