package me.whereareiam.yui.api.event.conversation;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.Conversation;
import org.jetbrains.annotations.NotNull;

/**
 * A conversation closed: code closed it, it was idle or open for too long, nobody it is for is left, or its channel
 * was deleted. Published once per conversation, with why, so whatever ran in it can stop.
 *
 * <pre>{@code
 * @EventListener
 * public void onClosed(ConversationClosedEvent event) {
 *     if (event.getConversation().getPurpose().equals(PURPOSE)) journeys.cancel(sessionOf(event.getConversation()));
 * }
 * }</pre>
 */
@Getter
@RequiredArgsConstructor
public class ConversationClosedEvent {
	private final @NotNull Conversation conversation;
	private final @NotNull Reason reason;

	/**
	 * Why a conversation closed.
	 */
	public enum Reason {
		/**
		 * Code closed it, such as the plugin whose work in it ended.
		 */
		CLOSED,

		/**
		 * Nobody wrote or clicked in it for its {@code close.idle}.
		 */
		IDLE,

		/**
		 * It was open for its {@code close.after}.
		 */
		OPEN_TOO_LONG,

		/**
		 * Code asked it to close unless someone wrote, and nobody did.
		 */
		QUIET,

		/**
		 * Nobody it is for is left in it.
		 */
		EMPTY,

		/**
		 * Its channel was deleted.
		 */
		CHANNEL_GONE
	}
}
