package me.whereareiam.yui.api.event.conversation;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import org.jetbrains.annotations.NotNull;

/**
 * A member left a voice conversation's channel, or moved to another. Bots are left out. Leaving the channel takes
 * nobody's part: whoever was a person of the conversation still is, and what happens when its owner leaves is the
 * opening code's to decide. The member is no longer among {@link VoiceConversation#getPresent()}.
 *
 * <pre>{@code
 * @EventListener
 * public void onLeft(ConversationVoiceLeftEvent event) {
 *     VoiceConversation room = event.getConversation();
 *     if (room.partOf(event.getMember()).filter(OWNER::equals).isPresent()) rooms.handOver(room);
 * }
 * }</pre>
 */
@Getter
@RequiredArgsConstructor
public class ConversationVoiceLeftEvent {
	private final @NotNull VoiceConversation conversation;

	/**
	 * Who left, by user id.
	 */
	private final long member;
}
