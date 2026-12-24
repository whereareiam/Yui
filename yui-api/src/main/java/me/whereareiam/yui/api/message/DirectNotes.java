package me.whereareiam.yui.api.message;

import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

/**
 * Single messages to one person, in their direct message with Yui, such as a notice with a button. Nothing is opened
 * for an answer: what the person writes there stays with the conversation that is, see
 * {@link me.whereareiam.yui.api.conversation.ConversationService}. A person has one direct message with Yui however
 * many servers they share with it, so Yui keeps for 90 days which server sent a note with buttons or menus, and only
 * that server's listeners hear of their use; keyed ones work after a restart too.
 *
 * <pre>{@code
 * notes.send(member, new MessageCreateBuilder().setEmbeds(embed).setComponents(ActionRow.of(button)).build())
 *         .exceptionally(unreachable -> tellThemElsewhere(member));
 * }</pre>
 */
public interface DirectNotes {
	/**
	 * @param person the person's user id
	 * @param note   the message
	 * @return completes with the message's id once Discord delivered it; fails when the person takes no direct messages
	 * from Yui, or is not there
	 */
	@NotNull CompletableFuture<Long> send(long person, @NotNull MessageCreateData note);

	/**
	 * @param person the person's user id
	 * @param note   the id of a message sent to them
	 * @param change what it shows from now on
	 * @return completes once it changed; fails when it is gone
	 */
	@NotNull CompletableFuture<Void> edit(long person, long note, @NotNull MessageEditData change);
}
