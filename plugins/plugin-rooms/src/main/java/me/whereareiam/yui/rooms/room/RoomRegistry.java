package me.whereareiam.yui.rooms.room;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.persistence.RoomStore;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

/**
 * The open rooms: their voice conversations, which Conversations holds, with what Rooms keeps of each by channel, kept
 * in the database as it changes. A member owns one room at a time.
 */
@Component
@RequiredArgsConstructor
public class RoomRegistry {
	private final Map<Long, KeptRoom> kept = new ConcurrentHashMap<>();
	private final @NotNull ConversationService conversations;
	private final @NotNull RoomStore store;

	/**
	 * @param channel a voice channel, by id
	 * @return the room it is
	 */
	public @NotNull Optional<Room> at(long channel) {
		return conversations.findByChannel(channel).flatMap(this::room);
	}

	/**
	 * @param member a member, by user id
	 * @return the room they own
	 */
	public @NotNull Optional<Room> ownedBy(long member) {
		return conversations.find(member, Rooms.ID).flatMap(this::room);
	}

	/**
	 * @param member a member, by user id
	 * @return whether they may take a room over or open one: they own none
	 */
	public boolean free(long member) {
		return conversations.find(member, Rooms.ID).isEmpty();
	}

	/**
	 * @param conversation a conversation
	 * @return the room it holds, when it is one of Rooms' voice conversations that Rooms keeps
	 */
	public @NotNull Optional<Room> room(@NotNull Conversation conversation) {
		if (!Rooms.ID.equals(conversation.getPurpose()) || !(conversation instanceof VoiceConversation voice)) return Optional.empty();

		return Optional.ofNullable(kept.get(voice.getChannel().getIdLong())).map(room -> new Room(voice, room));
	}

	/**
	 * @return every open room
	 */
	public @NotNull List<Room> all() {
		return kept.keySet().stream().map(this::at).flatMap(Optional::stream).toList();
	}

	/**
	 * @return what an earlier run kept, by channel
	 */
	public @NotNull List<KeptRoom> stored() {
		return store.all();
	}

	/**
	 * Takes a room in and keeps it.
	 *
	 * @param room what Rooms keeps of it
	 */
	public void add(@NotNull KeptRoom room) {
		kept.put(room.getChannel(), room);
		store.save(room);
	}

	/**
	 * Takes up a room an earlier run kept, as it was kept.
	 *
	 * @param room what Rooms kept of it
	 */
	public void takeUp(@NotNull KeptRoom room) {
		kept.put(room.getChannel(), room);
	}

	/**
	 * Changes what Rooms keeps of a room, and keeps it so.
	 *
	 * @param room   the room
	 * @param change what changes
	 * @return the room as it is now
	 */
	public @NotNull Room update(@NotNull Room room, @NotNull UnaryOperator<KeptRoom> change) {
		KeptRoom changed = kept.compute(room.channel(), (channel, current) -> change.apply(current == null ? room.getKept() : current));
		store.save(changed);

		return new Room(room.getConversation(), changed);
	}

	/**
	 * Forgets a room.
	 *
	 * @param channel the room's channel, by id
	 */
	public void remove(long channel) {
		kept.remove(channel);
		store.remove(channel);
	}
}
