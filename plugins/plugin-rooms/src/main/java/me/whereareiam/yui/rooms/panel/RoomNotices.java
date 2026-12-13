package me.whereareiam.yui.rooms.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.RoomMessages;
import me.whereareiam.yui.rooms.room.Room;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * What Yui writes in a room's chat, in the server's language: who was invited, kicked or handed the room.
 */
@Component
@RequiredArgsConstructor
public class RoomNotices {
	private static final RoomMessages.Notices NOTICES = new GeneratedRoomMessages().notices();

	private final @NotNull TextService texts;

	/**
	 * Mentions invited members in the room's chat, which they can see now; Discord tells them.
	 *
	 * @param room    the room
	 * @param members the members, by user id
	 */
	public void invited(@NotNull Room room, @NotNull Collection<Long> members) {
		if (!members.isEmpty()) say(room, NOTICES.invited(mentions(members), "<@" + room.owner() + ">"));
	}

	/**
	 * @param room    the room
	 * @param members the members kicked, by user id
	 */
	public void kicked(@NotNull Room room, @NotNull Collection<Long> members) {
		if (!members.isEmpty()) say(room, NOTICES.kicked(mentions(members)));
	}

	/**
	 * @param room   the room
	 * @param member its new owner, by user id
	 */
	public void handedOver(@NotNull Room room, long member) {
		say(room, NOTICES.handedOver("<@" + member + ">"));
	}

	private void say(Room room, Message text) {
		room.getConversation().send(texts.resolve(text));
	}

	private static String mentions(Collection<Long> members) {
		return members.stream().map(member -> "<@" + member + ">").collect(Collectors.joining(", "));
	}
}
