package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Conversations without Discord: each opens on the channel the test gives, as an {@link InMemoryVoiceConversation} when
 * the options name {@link ConversationType#VOICE} and as a thread otherwise, and stays open until it is closed or
 * nobody it is for is left in it. {@link #refuseOpening()} makes every later one fail to open, as when Discord refuses
 * the channel, and {@link #refuseOpening(ConversationRefusedException.Reason)} as when a limit of its purpose keeps it
 * closed; {@link #reopen} holds a new thread the same way, and a thread's rename changes nothing. Nothing is kept
 * over a restart, so {@link #resume} takes up nothing, and nothing closes on its own, so closing on quiet or on standing
 * empty is not counted.
 */
public final class InMemoryConversationService implements ConversationService {
	private final MessageChannel channel;
	private final List<InMemoryConversation> conversations = new ArrayList<>();
	private @Nullable RuntimeException refusal;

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
		if (refusal != null) return CompletableFuture.failedFuture(refusal);

		boolean voice = options.getVia() != null && options.getVia().contains(ConversationType.VOICE);
		InMemoryConversation held = voice ? new InMemoryVoiceConversation(purpose, people, channel, options) : new Held(purpose, people);
		conversations.add(held);

		return CompletableFuture.completedFuture((Conversation) held);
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
		if (refusal != null) return CompletableFuture.failedFuture(refusal);

		Held held = new Held(purpose, people);
		conversations.add(held);

		return CompletableFuture.completedFuture(held);
	}

	@Override
	public @NotNull Optional<Conversation> find(long member, @NotNull String purpose) {
		return conversations.stream()
				.filter(conversation -> conversation.isOpen() && conversation.getPurpose().equals(purpose))
				.map(Conversation.class::cast)
				.filter(conversation -> conversation.partOf(member).map(ConversationPart::isCounted).orElse(false))
				.findFirst();
	}

	@Override
	public @NotNull Optional<Conversation> findByChannel(long channel) {
		return conversations.stream()
				.filter(conversation -> conversation.isOpen() && this.channel.getIdLong() == channel)
				.map(Conversation.class::cast)
				.findFirst();
	}

	@Override
	public @NotNull CompletableFuture<Void> close(@NotNull Conversation conversation) {
		conversations.stream().filter(held -> held == conversation).forEach(InMemoryConversation::close);

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * Makes every conversation opened from now on fail to open.
	 */
	public void refuseOpening() {
		refusal = new IllegalStateException("No conversation opens");
	}

	/**
	 * Makes every conversation opened from now on refused, as when a limit of its purpose keeps it closed.
	 *
	 * @param reason the limit that keeps it closed
	 */
	public void refuseOpening(@NotNull ConversationRefusedException.Reason reason) {
		refusal = new ConversationRefusedException(reason, "No conversation now: " + reason);
	}

	private final class Held extends InMemoryConversation implements ThreadConversation {
		private Held(String purpose, Map<Long, ConversationPart> people) {
			super(purpose, people, channel);
		}

		@Override
		public @NotNull ConversationType getType() {
			return ConversationType.THREAD;
		}

		@Override
		public @NotNull CompletableFuture<Void> rename(@NotNull String name) {
			return CompletableFuture.completedFuture(null);
		}
	}
}
