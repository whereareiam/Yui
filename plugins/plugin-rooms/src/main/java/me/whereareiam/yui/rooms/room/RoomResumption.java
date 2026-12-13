package me.whereareiam.yui.rooms.room;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.departure.RoomDepartures;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Takes up the rooms an earlier run left, as Rooms starts: Conversations gives back each room's voice conversation,
 * taken up with the options its kept setup makes; Rooms keeps its panel again, and lets an owner who left while Yui was
 * away take effect. A kept room whose conversation is gone is forgotten.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoomResumption {
	private final @NotNull ConversationService conversations;
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomOptions options;
	private final @NotNull RoomPanel panel;
	private final @NotNull RoomDepartures departures;

	public void resume() {
		Map<Long, KeptRoom> stored = registry.stored().stream().collect(Collectors.toMap(KeptRoom::getChannel, Function.identity()));
		conversations.resume(Rooms.ID, kept -> options(stored, kept)).thenAccept(taken -> {
			Set<Long> forgotten = new HashSet<>(stored.keySet());
			taken.forEach(conversation -> forgotten.remove(conversation.getChannel().getIdLong()));
			forgotten.forEach(registry::remove);
			stored.values().stream().filter(kept -> !forgotten.contains(kept.getChannel())).forEach(registry::takeUp);

			List<Room> rooms = taken.stream().map(this::room).flatMap(Optional::stream).toList();
			rooms.forEach(room -> {
				panel.keep(room);
				departures.resumed(room);
			});
			if (!rooms.isEmpty()) log.info("[Rooms] Took up {} rooms", rooms.size());
		});
	}

	// What a kept conversation is taken up with: the options its room's setup makes, or none for one Rooms forgot.
	private ConversationOptions options(Map<Long, KeptRoom> stored, ConversationPersistence.Stored kept) {
		KeptRoom room = stored.get(kept.getChannel());
		if (room == null) return ConversationOptions.none();

		long owner = kept.getPeople().entrySet().stream()
				.filter(person -> person.getValue().equals(Room.OWNER))
				.map(Map.Entry::getKey)
				.findFirst()
				.orElse(0L);

		return options.of(room, owner, null);
	}

	// A conversation Rooms kept no room of is closed: nothing could run it.
	private Optional<Room> room(Conversation conversation) {
		Optional<Room> room = registry.room(conversation);
		if (room.isEmpty()) conversations.close(conversation);

		return room;
	}
}
