package me.whereareiam.yui.api.event.conversation;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import org.jetbrains.annotations.NotNull;

/**
 * A member joined a voice conversation's channel: one of its people, or anyone else its access lets in. Bots are left
 * out. The member is among {@link VoiceConversation#getPresent()} already.
 *
 * <pre>{@code
 * @EventListener
 * public void onJoined(ConversationVoiceJoinedEvent event) {
 *     if (event.getConversation().getPurpose().equals("rooms")) panels.greet(event.getConversation(), event.getMember());
 * }
 * }</pre>
 */
@Getter
@RequiredArgsConstructor
public class ConversationVoiceJoinedEvent {
	private final @NotNull VoiceConversation conversation;

	/**
	 * Who joined, by user id.
	 */
	private final long member;
}
