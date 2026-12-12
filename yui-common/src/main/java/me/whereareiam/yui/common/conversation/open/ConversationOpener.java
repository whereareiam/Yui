package me.whereareiam.yui.common.conversation.open;

import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.OpenConversation;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Opens conversations of one type. A failure means the type does not work for these members now, and the next type
 * is tried.
 */
public interface ConversationOpener {
	/**
	 * @return the type of conversation it opens
	 */
	@NotNull ConversationType type();

	/**
	 * Opens a conversation of its type.
	 *
	 * @param purpose what it is for
	 * @param members the members in it, by user id
	 * @param setup   how it is opened and behaves
	 * @return the open conversation, or failed when the type does not work for these members now
	 */
	@NotNull CompletableFuture<OpenConversation> open(
			@NotNull String purpose,
			@NotNull Set<Long> members,
			@NotNull ConversationSetup setup
	);

	/**
	 * Takes up a conversation of its type that an earlier run of Yui opened, as it is: nobody is greeted again.
	 *
	 * @param stored the kept conversation
	 * @param setup  how it behaves from now on
	 * @return the open conversation, or failed when its channel is gone or closed
	 */
	@NotNull CompletableFuture<OpenConversation> adopt(@NotNull ConversationPersistence.Stored stored, @NotNull ConversationSetup setup);

	/**
	 * The first message: the members mentioned, when the setup says so, then its message.
	 */
	static @NotNull String greeting(@NotNull Set<Long> members, @NotNull ConversationSetup setup) {
		StringBuilder greeting = new StringBuilder();
		if (setup.isMention()) members.forEach(member -> greeting.append("<@").append(member).append("> "));
		if (setup.getTexts().getMessage() != null) greeting.append(setup.getTexts().getMessage());

		return greeting.toString().trim();
	}
}
