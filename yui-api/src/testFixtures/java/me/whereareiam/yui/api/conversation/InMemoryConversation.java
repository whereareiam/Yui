package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * What every conversation {@link InMemoryConversationService} holds has: its purpose, its people with their parts, the
 * channel the test gave, and whether it is open or its closing paused. It closes once nobody it is for is left in it.
 */
abstract class InMemoryConversation {
	private final String purpose;
	private final Map<Long, ConversationPart> people;
	private final MessageChannel channel;
	private boolean paused;
	private boolean open = true;

	InMemoryConversation(String purpose, Map<Long, ConversationPart> people, MessageChannel channel) {
		this.purpose = purpose;
		this.people = new LinkedHashMap<>(people);
		this.channel = channel;
	}

	public @NotNull String getPurpose() {
		return purpose;
	}

	public @NotNull Map<Long, ConversationPart> getPeople() {
		return Map.copyOf(people);
	}

	public abstract @NotNull ConversationType getType();

	public @NotNull MessageChannel getChannel() {
		return channel;
	}

	public @NotNull CompletableFuture<Message> send(@NotNull String content) {
		return channel.sendMessage(content).submit();
	}

	public @NotNull CompletableFuture<Void> add(long user, @NotNull ConversationPart part) {
		people.put(user, part);
		return CompletableFuture.completedFuture(null);
	}

	public @NotNull CompletableFuture<Void> remove(long user) {
		people.remove(user);
		if (people.values().stream().noneMatch(ConversationPart::isCounted)) open = false;

		return CompletableFuture.completedFuture(null);
	}

	public void pauseClosing() {
		paused = true;
	}

	public void resumeClosing() {
		paused = false;
	}

	public boolean isClosingPaused() {
		return paused;
	}

	public void closeIfQuiet(@NotNull Duration within) {
	}

	public void touch() {
	}

	public boolean isOpen() {
		return open;
	}

	void close() {
		open = false;
	}
}
