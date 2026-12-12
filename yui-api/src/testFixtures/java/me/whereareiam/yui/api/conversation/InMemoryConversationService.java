package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Conversations without Discord threads: each opens as a thread on the channel the test gives, and stays open until it
 * is closed. {@link #refuseOpening()} makes every later one fail to open, as when Discord refuses the thread.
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
			@NotNull Collection<Long> members,
			@NotNull ConversationOptions options
	) {
		if (refusing) return CompletableFuture.failedFuture(new IllegalStateException("No conversation opens"));

		Held conversation = new Held(purpose, Set.copyOf(members));
		conversations.add(conversation);

		return CompletableFuture.completedFuture(conversation);
	}

	@Override
	public @NotNull Optional<Conversation> find(long member, @NotNull String purpose) {
		return conversations.stream()
				.filter(conversation -> conversation.open && conversation.purpose.equals(purpose))
				.filter(conversation -> conversation.members.contains(member))
				.map(Conversation.class::cast)
				.findFirst();
	}

	@Override
	public @NotNull CompletableFuture<Void> close(@NotNull Conversation conversation) {
		conversations.stream().filter(held -> held == conversation).forEach(held -> held.open = false);

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * Makes every conversation opened from now on fail to open.
	 */
	public void refuseOpening() {
		refusing = true;
	}

	private final class Held implements Conversation {
		private final String purpose;
		private final Set<Long> members;
		private boolean open = true;

		private Held(String purpose, Set<Long> members) {
			this.purpose = purpose;
			this.members = members;
		}

		@Override
		public @NotNull String getPurpose() {
			return purpose;
		}

		@Override
		public @NotNull Set<Long> getMembers() {
			return members;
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
		public boolean isOpen() {
			return open;
		}
	}
}
