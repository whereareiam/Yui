package me.whereareiam.yui.rooms.room;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.conversation.config.VoiceOptions;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.rooms.channel.RoomEntries;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.model.KeptRoom;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * What a room's voice conversation is opened and taken up with: only as a voice channel, in its category, letting in
 * whom {@link RoomEntries} names, with its member limit and name. What {@code conversations.yml} says of an empty
 * channel stays, so a room closes once it stood empty for {@code defaults.voice.empty}; but a room never closes while
 * someone is in it, so no quiet time or lifetime closes it, and a member owns one room at a time, without a wait between
 * two.
 */
@Component
@RequiredArgsConstructor
public class RoomOptions {
	private final @NotNull RoomEntries entries;
	private final @NotNull RoomTexts words;

	/**
	 * @param room     what Rooms keeps of the room, or what a new room opens with
	 * @param owner    the room's owner, by user id
	 * @param category where it opens; null for the categories of {@code defaults.voice} in {@code conversations.yml}
	 * @return the options of its conversation
	 */
	public @NotNull ConversationOptions of(@NotNull KeptRoom room, long owner, @Nullable CategoryRef category) {
		return ConversationOptions.builder()
				.via(List.of(ConversationType.VOICE))
				.close(new Conversations.Close())
				.limit(oneAtATime())
				.voice(VoiceOptions.builder()
						.category(category)
						.access(entries.of(room))
						.limit(room.getSetup().getLimit())
						.build())
				.texts(new ConversationOptions.Texts(words.name(room.getSetup(), words.memberName(owner)), null, null))
				.build();
	}

	private static Conversations.Limit oneAtATime() {
		Conversations.Limit limit = new Conversations.Limit();
		limit.setOpen(1);

		return limit;
	}
}
