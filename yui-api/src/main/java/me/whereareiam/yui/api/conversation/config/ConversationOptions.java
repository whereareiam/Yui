package me.whereareiam.yui.api.conversation.config;

import lombok.Builder;
import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What one call to {@link ConversationService#open} changes for its own use case: what every type shares, and a group
 * for each type that is read when that type is tried. Everything left out comes from the {@code defaults} of
 * {@code conversations.yml}: a close, limit or transcript given here replaces the default one as a whole, and a type's
 * group replaces the file's group of that type field by field, each field it leaves out being the file's.
 *
 * <pre>{@code
 * conversations.open("onboarding", List.of(memberId), ConversationOptions.builder()
 *         .via(List.of(ConversationType.THREAD, ConversationType.DIRECT))
 *         .thread(ThreadOptions.builder().parent(verifyChannelId).build())
 *         .texts(new ConversationOptions.Texts("onboarding-" + member.getEffectiveName(), welcome, null))
 *         .build());
 *
 * conversations.open("rooms", Map.of(ownerId, OWNER), ConversationOptions.builder()
 *         .via(List.of(ConversationType.VOICE))
 *         .voice(VoiceOptions.builder().category(CategoryRef.of("rooms")).limit(5).access(everyone).build())
 *         .texts(new ConversationOptions.Texts(owner.getEffectiveName() + "'s room", null, null))
 *         .build());
 * }</pre>
 */
@Value
@Builder
public class ConversationOptions {
	@Nullable List<ConversationType> via;
	@Nullable Boolean mention;
	@Nullable List<RoleRef> staff;
	Conversations.@Nullable Close close;
	Conversations.@Nullable Limit limit;
	Conversations.@Nullable Transcript transcript;

	/**
	 * What it changes when it opens as a private thread.
	 */
	@Builder.Default
	@NotNull ThreadOptions thread = ThreadOptions.none();

	/**
	 * What it changes when it opens as a temporary text channel.
	 */
	@Builder.Default
	@NotNull ChannelOptions channel = ChannelOptions.none();

	/**
	 * What it changes when it opens as a temporary voice channel.
	 */
	@Builder.Default
	@NotNull VoiceOptions voice = VoiceOptions.none();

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
