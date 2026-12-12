package me.whereareiam.yui.common.conversation.open;

import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Opens conversations of one type. A failure means the type does not work for these people now, and the next type is
 * tried.
 */
public interface ConversationOpener {
	/**
	 * @return the type of conversation it opens
	 */
	@NotNull ConversationType type();

	/**
	 * Opens a conversation of its type and lets everyone in.
	 *
	 * @param purpose what it is for
	 * @param people  everyone in it, by user id, with their part
	 * @param setup   how it is opened and behaves
	 * @return where it is held, or failed when the type does not work for these people now
	 */
	@NotNull CompletableFuture<ConversationVenue> open(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationSetup setup
	);

	/**
	 * Takes up a conversation of its type that an earlier run of Yui opened, as it is: nobody is greeted again.
	 *
	 * @param stored the kept conversation
	 * @param setup  how it behaves from now on
	 * @return where it is held, or failed when its channel is gone or closed
	 */
	@NotNull CompletableFuture<ConversationVenue> adopt(@NotNull ConversationPersistence.Stored stored, @NotNull ConversationSetup setup);

	/**
	 * Opens a closed conversation of its type again, without a greeting, and lets everyone in.
	 *
	 * @param thread the closed conversation's thread
	 * @param people everyone in it, by user id, with their part
	 * @param setup  how it behaves from now on
	 * @return where it is held, or failed when its type cannot be opened again
	 */
	default @NotNull CompletableFuture<ConversationVenue> reopen(
			@NotNull ThreadChannel thread,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationSetup setup
	) {
		return CompletableFuture.failedFuture(new UnsupportedOperationException("A " + type() + " conversation is not opened again"));
	}

	/**
	 * The first message: the counted people mentioned, when the setup says so, then its message.
	 */
	static @NotNull String greeting(@NotNull Map<Long, ConversationPart> people, @NotNull ConversationSetup setup) {
		StringBuilder greeting = new StringBuilder();
		if (setup.isMention())
			people.forEach((user, part) -> {
				if (part.isCounted()) greeting.append("<@").append(user).append("> ");
			});
		if (setup.getTexts().getMessage() != null) greeting.append(setup.getTexts().getMessage());

		return greeting.toString().trim();
	}
}
