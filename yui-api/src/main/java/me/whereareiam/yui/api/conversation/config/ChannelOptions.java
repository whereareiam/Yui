package me.whereareiam.yui.api.conversation.config;

import lombok.Builder;
import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a call changes for a conversation it opens as a temporary text channel: each setting it names replaces the one
 * of {@code defaults.channel} in {@code conversations.yml}, and each it leaves out is the file's.
 *
 * <pre>{@code
 * ConversationOptions.builder().channel(ChannelOptions.builder().category(CategoryRef.of("tickets")).build())
 * }</pre>
 *
 * @see me.whereareiam.yui.api.model.config.Conversations.Channel
 */
@Value
@Builder
public class ChannelOptions {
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
	 * @return options that change nothing
	 */
	public static @NotNull ChannelOptions none() {
		return builder().build();
	}
}
