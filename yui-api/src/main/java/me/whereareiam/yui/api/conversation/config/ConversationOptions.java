package me.whereareiam.yui.api.conversation.config;

import lombok.Builder;
import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What one call to {@link ConversationService#open} changes for its own use case.
 * Everything left out comes from the {@code defaults} of {@code conversations.yml}; a close, limit or transcript
 * given here replaces the default one as a whole.
 *
 * <pre>{@code
 * conversations.open("onboarding", List.of(memberId), ConversationOptions.builder()
 *         .via(List.of(ConversationType.THREAD, ConversationType.DIRECT))
 *         .parent(verifyChannelId)
 *         .texts(new ConversationOptions.Texts("onboarding-" + member.getEffectiveName(), welcome, null))
 *         .build());
 * }</pre>
 */
@Value
@Builder
public class ConversationOptions {
	@Nullable List<ConversationType> via;
	@Nullable ChannelRef parent;
	@Nullable Boolean mention;
	@Nullable List<RoleRef> staff;
	Conversations.@Nullable Close close;
	Conversations.@Nullable Limit limit;
	Conversations.@Nullable Transcript transcript;

	/**
	 * What the members read of the conversation; none unless given.
	 */
	@Builder.Default
	@NotNull Texts texts = Texts.NONE;

	/**
	 * @return options that change nothing
	 */
	public static @NotNull ConversationOptions none() {
		return builder().build();
	}

	/**
	 * The texts of a conversation, each in the members' language.
	 */
	@Value
	public static class Texts {
		/**
		 * No name, no first message and Yui's own closing texts.
		 */
		public static final @NotNull Texts NONE = new Texts(null, null, null);

		/**
		 * The thread's or channel's name; the conversation's purpose without one.
		 */
		@Nullable String name;

		/**
		 * The first message; none without one.
		 */
		@Nullable String message;

		/**
		 * What its people read before it closes on its own, its purpose's own; each text it leaves out, and all
		 * without them, are Yui's own of {@code conversations.yml}.
		 */
		@Nullable ClosingTexts closing;
	}
}
