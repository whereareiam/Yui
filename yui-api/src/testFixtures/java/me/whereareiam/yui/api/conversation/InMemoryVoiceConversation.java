package me.whereareiam.yui.api.conversation;

import lombok.Getter;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedSet;
import java.util.concurrent.CompletableFuture;

/**
 * A voice conversation {@link InMemoryConversationService} holds without Discord: the options it was opened with, its
 * name, member limit and access as code last gave them, and whoever the test lets {@link #join} or {@link #leave}, in
 * the order they came.
 *
 * <pre>{@code
 * InMemoryVoiceConversation room = (InMemoryVoiceConversation) conversations.open("rooms", people, options).join();
 * room.join(guest);
 * assertEquals(5, room.getLimit());
 * }</pre>
 */
@Getter
public final class InMemoryVoiceConversation extends InMemoryConversation implements VoiceConversation {
	/**
	 * What the call that opened it gave.
	 */
	private final @NotNull ConversationOptions options;

	/**
	 * Its channel's name: the options' name until {@link #rename}, the purpose without one.
	 */
	private @NotNull String name;

	/**
	 * Its channel's member limit: the options' until {@link #limitUsers}, 0 without one.
	 */
	private int limit;

	private @NotNull List<AccessEntry> access;

	private final SequencedSet<Long> present = new LinkedHashSet<>();

	InMemoryVoiceConversation(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull MessageChannel channel,
			@NotNull ConversationOptions options
	) {
		super(purpose, people, channel);
		this.options = options;
		this.name = Objects.requireNonNullElse(options.getTexts().getName(), purpose);
		this.limit = Objects.requireNonNullElse(options.getVoice().getLimit(), 0);
		this.access = List.copyOf(Objects.requireNonNullElse(options.getVoice().getAccess(), List.of()));
	}

	@Override
	public @NotNull ConversationType getType() {
		return ConversationType.VOICE;
	}

	@Override
	public @NotNull CompletableFuture<Void> rename(@NotNull String name) {
		this.name = name;
		return CompletableFuture.completedFuture(null);
	}

	@Override
	public @NotNull CompletableFuture<Void> access(@NotNull List<AccessEntry> entries) {
		this.access = List.copyOf(entries);
		return CompletableFuture.completedFuture(null);
	}

	@Override
	public @NotNull SequencedSet<Long> getPresent() {
		return Collections.unmodifiableSequencedSet(new LinkedHashSet<>(present));
	}

	@Override
	public @NotNull CompletableFuture<Void> limitUsers(int limit) {
		if (limit < 0 || limit > 99) return CompletableFuture.failedFuture(new IllegalArgumentException("A member limit is 0 to 99"));

		this.limit = limit;
		return CompletableFuture.completedFuture(null);
	}

	/**
	 * A member comes into its voice channel, after whoever is in it.
	 *
	 * @param member the member, by user id
	 */
	public void join(long member) {
		present.add(member);
	}

	/**
	 * A member goes out of its voice channel.
	 *
	 * @param member the member, by user id
	 */
	public void leave(long member) {
		present.remove(member);
	}
}
