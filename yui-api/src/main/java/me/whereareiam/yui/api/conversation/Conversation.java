package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Yui talking privately with people for one purpose: a {@link DmConversation}, a {@link ThreadConversation}, a
 * {@link ChannelConversation} or a {@link VoiceConversation}. {@link ConversationService} opens and closes it; it
 * closes on its own when {@code conversations.yml} or the options it was opened with say, unless its closing is paused.
 * This type has what every conversation has; what only some have, such as a name or who is present, is on its kind:
 *
 * <pre>{@code
 * switch (conversation) {
 *     case VoiceConversation room -> room.limitUsers(5);
 *     case ThreadConversation thread -> thread.rename("solved");
 *     default -> { }
 * }
 * }</pre>
 *
 * <p>Everyone in it has a {@link ConversationPart} that the code which opened it named. People may be added and
 * removed while it is open, except in a direct message, which stays between Yui and one member.</p>
 */
public sealed interface Conversation
		permits DmConversation, ThreadConversation, ChannelConversation, VoiceConversation {
	/**
	 * @return what the conversation is for, such as {@code onboarding}
	 */
	@NotNull String getPurpose();

	/**
	 * @return everyone in it, by user id, with their part
	 */
	@NotNull Map<Long, ConversationPart> getPeople();

	/**
	 * @param part a part
	 * @return the people in it who have that part, by user id
	 */
	default @NotNull Set<Long> people(@NotNull ConversationPart part) {
		return getPeople().entrySet().stream()
				.filter(person -> person.getValue().equals(part))
				.map(Map.Entry::getKey)
				.collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * @param user a user id
	 * @return their part, when they are in it
	 */
	default @NotNull Optional<ConversationPart> partOf(long user) {
		return Optional.ofNullable(getPeople().get(user));
	}

	@NotNull ConversationType getType();

	/**
	 * @return where its messages are
	 */
	@NotNull MessageChannel getChannel();

	@NotNull CompletableFuture<Message> send(@NotNull String content);

	/**
	 * Lets someone into it with a part, or gives someone in it another part. A counted part is held to the purpose's
	 * limit like a new conversation.
	 *
	 * @param user a user id
	 * @param part their part
	 * @return completes once they are in, or failed with
	 * {@link me.whereareiam.yui.api.exception.ConversationRefusedException} when a limit keeps them out, or with an
	 * {@link UnsupportedOperationException} in a direct message
	 */
	@NotNull CompletableFuture<Void> add(long user, @NotNull ConversationPart part);

	/**
	 * Takes someone out of it. Once nobody of a counted part is left, it closes.
	 *
	 * @param user a user id
	 * @return completes once they are out
	 */
	@NotNull CompletableFuture<Void> remove(long user);

	/**
	 * Stops it closing on its own, after quiet, after its lifetime or, for a voice conversation, after it stood empty,
	 * until {@link #resumeClosing()}; it is kept so over a restart. Closing it by code still works.
	 */
	void pauseClosing();

	/**
	 * Lets it close on its own again, counting its quiet from now.
	 */
	void resumeClosing();

	/**
	 * @return whether its closing on its own is paused
	 */
	boolean isClosingPaused();

	/**
	 * Closes it, without a warning, unless someone writes in it within the given time; a message, or {@link #touch()},
	 * cancels this and its quiet counts as usual again. It works while closing is paused.
	 *
	 * @param within how long it waits for a message
	 */
	void closeIfQuiet(@NotNull Duration within);

	/**
	 * Counts as a message: its quiet starts again, and a close it was warned of or asked by {@link #closeIfQuiet} is
	 * called off.
	 */
	void touch();

	/**
	 * @return false once it is closed
	 */
	boolean isOpen();
}
