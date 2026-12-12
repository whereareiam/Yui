package me.whereareiam.yui.api.conversation;

import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Opens conversations: Yui talking privately with people for a purpose. {@code conversations.yml} says which types
 * this server allows and how a conversation behaves by default; each call may change that for its own use case.
 *
 * <pre>{@code
 * conversations.find(memberId, "onboarding")
 *         .map(CompletableFuture::completedFuture)
 *         .orElseGet(() -> conversations.open("onboarding", List.of(memberId)))
 *         .thenAccept(conversation -> conversation.send("Welcome!"));
 * }</pre>
 *
 * <p>The types are tried in order until one works; a conversation with more than one person is never direct. Each
 * call to {@code open} opens a new conversation, unless a limit of the purpose keeps it closed: code that wants a
 * member's open one asks {@link #find} first. After a restart, the code that opened conversations takes them up with
 * {@link #resume}; those nobody takes up close once Yui has started.</p>
 */
public interface ConversationService {
	/**
	 * Opens a conversation the way {@code conversations.yml} says, with everyone as a {@link ConversationPart#MEMBER}.
	 *
	 * @param purpose what it is for, such as {@code onboarding}
	 * @param members the members in it, by user id
	 * @return the conversation, or failed with {@link me.whereareiam.yui.api.exception.ConversationRefusedException} when
	 * no type works or a limit keeps it closed
	 */
	default @NotNull CompletableFuture<Conversation> open(@NotNull String purpose, @NotNull Collection<Long> members) {
		return open(purpose, members, ConversationOptions.none());
	}

	/**
	 * Opens a conversation with everyone as a {@link ConversationPart#MEMBER}, with what the options change.
	 *
	 * @param purpose what it is for
	 * @param members the members in it, by user id
	 * @param options what this use case changes
	 * @return the conversation, or failed with {@link me.whereareiam.yui.api.exception.ConversationRefusedException}
	 */
	default @NotNull CompletableFuture<Conversation> open(
			@NotNull String purpose,
			@NotNull Collection<Long> members,
			@NotNull ConversationOptions options
	) {
		Map<Long, ConversationPart> people = new LinkedHashMap<>();
		members.forEach(member -> people.put(member, ConversationPart.MEMBER));

		return open(purpose, people, options);
	}

	/**
	 * Opens a conversation with people of the parts given, with what the options change. At least one of them has a
	 * counted part, and only counted people are held to the purpose's limits.
	 *
	 * @param purpose what it is for
	 * @param people  everyone in it, by user id, with their part
	 * @param options what this use case changes
	 * @return the conversation, or failed with {@link me.whereareiam.yui.api.exception.ConversationRefusedException}
	 */
	@NotNull CompletableFuture<Conversation> open(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationOptions options
	);

	/**
	 * Takes up every conversation of a purpose that was open when Yui stopped, as it was: nobody is greeted again, and
	 * everyone keeps their part. Call it as the code that opens them starts; once Yui has started, the kept ones nobody
	 * took up are closed.
	 *
	 * @param purpose what they are for
	 * @param options how each behaves from now on, from what was kept of it
	 * @return the conversations taken up; one whose channel is gone is left out and forgotten
	 */
	@NotNull CompletableFuture<List<Conversation>> resume(
			@NotNull String purpose,
			@NotNull Function<ConversationPersistence.Stored, ConversationOptions> options
	);

	/**
	 * Opens a closed conversation's thread again: it is unarchived and unlocked, and its people let in. It is held to the
	 * purpose's limits like a new one. Only a thread can be opened again; a closed channel is deleted, and a direct
	 * message never closes.
	 *
	 * @param purpose what it is for
	 * @param thread  the thread, such as the one a button was pressed in
	 * @param people  everyone in it, by user id, with their part
	 * @param options how it behaves from now on
	 * @return the conversation, or failed with {@link me.whereareiam.yui.api.exception.ConversationRefusedException} when
	 * a limit keeps it closed, or with an {@link IllegalStateException} when it is open already
	 */
	@NotNull CompletableFuture<ThreadConversation> reopen(
			@NotNull String purpose,
			@NotNull ThreadChannel thread,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationOptions options
	);

	/**
	 * @param member  a user id
	 * @param purpose what the conversation is for
	 * @return the open conversation of that purpose the member is in with a counted part
	 */
	@NotNull Optional<Conversation> find(long member, @NotNull String purpose);

	/**
	 * @param channel a channel, thread or direct message channel, by id
	 * @return the open conversation held there
	 */
	@NotNull Optional<Conversation> findByChannel(long channel);

	/**
	 * Closes a conversation now: a thread is archived and locked, a channel deleted. Its transcript goes where the
	 * options say.
	 *
	 * @param conversation the conversation
	 * @return completes once it is closed
	 */
	@NotNull CompletableFuture<Void> close(@NotNull Conversation conversation);
}
