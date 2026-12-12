package me.whereareiam.yui.api.conversation.config;

import lombok.Builder;
import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a call changes for a conversation it opens as a private thread: each setting it names replaces the one of
 * {@code defaults.thread} in {@code conversations.yml}, and each it leaves out is the file's.
 *
 * <pre>{@code
 * ConversationOptions.builder().thread(ThreadOptions.builder().parent(ChannelRef.of("tickets")).build())
 * }</pre>
 *
 * @see me.whereareiam.yui.api.model.config.Conversations.Thread
 */
@Value
@Builder
public class ThreadOptions {
	/**
	 * The channel the thread is made under.
	 */
	@Nullable ChannelRef parent;

	/**
	 * @return options that change nothing
	 */
	public static @NotNull ThreadOptions none() {
		return builder().build();
	}
}
