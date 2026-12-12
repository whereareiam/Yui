package me.whereareiam.yui.common.conversation;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * How one conversation is opened and behaves: the {@code defaults} of {@code conversations.yml} with what its
 * options change, the types this server does not allow left out, and no direct message for several people.
 */
@Value
@Builder(access = AccessLevel.PRIVATE)
public class ConversationSetup {
	/**
	 * The types to try, in order.
	 */
	@NotNull List<ConversationType> via;

	/**
	 * What each type is opened with, read only when that type is tried.
	 */
	@NotNull Placement placement;

	boolean mention;
	@NotNull List<RoleRef> staff;
	Conversations.@NotNull Close close;
	Conversations.@NotNull Limit limit;
	Conversations.@NotNull Transcript transcript;

	/**
	 * The thread's or channel's name, the first message, and what its people read before it closes on its own.
	 */
	ConversationOptions.@NotNull Texts texts;

	public static @NotNull ConversationSetup of(@NotNull Conversations config, @NotNull ConversationOptions options, int people) {
		Conversations.Defaults defaults = config.getDefaults();
		List<ConversationType> via = Objects.requireNonNullElse(options.getVia(), defaults.getVia()).stream()
				.filter(type -> allowed(config.getTypes(), type))
				.filter(type -> type != ConversationType.DIRECT || people == 1)
				.distinct()
				.toList();

		return ConversationSetup.builder()
				.via(via)
				.placement(new Placement(
						defaults.getThread().with(options.getThread()),
						defaults.getChannel().with(options.getChannel()),
						defaults.getVoice().with(options.getVoice())
				))
				.mention(Objects.requireNonNullElse(options.getMention(), defaults.isMention()))
				.staff(Objects.requireNonNullElse(options.getStaff(), defaults.getStaff()))
				.close(Objects.requireNonNullElse(options.getClose(), defaults.getClose()))
				.limit(Objects.requireNonNullElse(options.getLimit(), defaults.getLimit()))
				.transcript(Objects.requireNonNullElse(options.getTranscript(), defaults.getTranscript()))
				.texts(options.getTexts())
				.build();
	}

	private static boolean allowed(@NotNull Conversations.Types types, @NotNull ConversationType type) {
		return switch (type) {
			case DIRECT -> types.getDirect().isEnabled();
			case THREAD -> types.getThread().isEnabled();
			case CHANNEL -> types.getChannel().isEnabled();
			case VOICE -> types.getVoice().isEnabled();
		};
	}

	/**
	 * What each type of conversation is opened with: the file's group of that type, with what the call's group names in
	 * place of its own.
	 */
	@Value
	public static class Placement {
		Conversations.@NotNull Thread thread;
		Conversations.@NotNull Channel channel;
		Conversations.@NotNull Voice voice;
	}
}
