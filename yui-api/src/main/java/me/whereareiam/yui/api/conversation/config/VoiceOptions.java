package me.whereareiam.yui.api.conversation.config;

import lombok.Builder;
import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a call changes for a conversation it opens as a temporary voice channel: each setting it names replaces the one
 * of {@code defaults.voice} in {@code conversations.yml}, and each it leaves out is the file's.
 *
 * <pre>{@code
 * ConversationOptions.builder()
 *         .via(List.of(ConversationType.VOICE))
 *         .voice(VoiceOptions.builder()
 *                 .category(CategoryRef.of("rooms"))
 *                 .limit(5)
 *                 .access(List.of(new AccessEntry(AccessLevel.VOICE, Requirements.none(), null, null)))
 *                 .build())
 * }</pre>
 *
 * @see me.whereareiam.yui.api.model.config.Conversations.Voice
 */
@Value
@Builder
public class VoiceOptions {
	/**
	 * The one category the channel is made in, in place of the file's list; a full or missing one fails the type, and
	 * the next is tried.
	 */
	@Nullable CategoryRef category;

	/**
	 * The entries the channel lets in besides its people and staff, in place of the file's; an empty list lets in
	 * nobody else.
	 */
	@Nullable List<AccessEntry> access;

	/**
	 * The most members the channel takes at once, 1 to 99, or 0 for no limit.
	 */
	@Nullable Integer limit;

	/**
	 * How long the channel stands empty before the conversation closes.
	 */
	@Nullable Duration empty;

	/**
	 * @return options that change nothing
	 */
	public static @NotNull VoiceOptions none() {
		return builder().build();
	}
}
