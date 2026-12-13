package me.whereareiam.yui.rooms.departure;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceJoinedEvent;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceLeftEvent;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Succession;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import me.whereareiam.yui.rooms.room.RoomService;
import me.whereareiam.yui.rooms.type.Departure;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * What happens to a room when its owner leaves it and others stay, as its setup says: it stays theirs, passes on or to
 * the member they named, closes, or Yui asks them ({@link LeavingPrompt}). A member who owns a room takes no second. An
 * owner who comes back before answering is no longer asked.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoomDepartures {
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomService rooms;
	private final @NotNull LeavingPrompt leaving;
	private final @NotNull ObjectProvider<RoomSettings> settings;

	@EventListener
	public void onLeft(@NotNull ConversationVoiceLeftEvent event) {
		registry.room(event.getConversation())
				.filter(room -> event.getMember() == room.owner() && room.ownerAway())
				.ifPresent(room -> follow(room, room.setup().getDeparture()));
	}

	@EventListener
	public void onJoined(@NotNull ConversationVoiceJoinedEvent event) {
		registry.room(event.getConversation())
				.filter(room -> event.getMember() == room.owner())
				.ifPresent(room -> leaving.cancel(room.channel()));
	}

	/**
	 * A room was taken up after a restart: an owner who left while Yui was away, and was not asked yet, has their room's
	 * setup take effect.
	 *
	 * @param room the room
	 */
	public void resumed(@NotNull Room room) {
		if (room.ownerAway() && !leaving.isAsked(room.channel())) follow(room, room.setup().getDeparture());
	}

	/**
	 * The owner Yui asked answered.
	 *
	 * @param channel   the room's channel, by id
	 * @param departure what they picked
	 */
	public void answered(long channel, @NotNull Departure departure) {
		registry.at(channel).ifPresent(room -> follow(room, departure));
	}

	/**
	 * The owner Yui asked picked whom the room passes to: it does when that member is still in it and owns no room, or
	 * else passes on.
	 *
	 * @param channel the room's channel, by id
	 * @param heir    the member they picked, by user id
	 */
	public void passedTo(long channel, long heir) {
		registry.at(channel).ifPresent(room -> settle(room, room.passingTo(heir, registry::free)));
	}

	/**
	 * The owner Yui asked did not answer in time: the server's default happens.
	 *
	 * @param channel the room's channel, by id
	 */
	public void unanswered(long channel) {
		answered(channel, settings.getObject().getDefaults().unanswered());
	}

	private void follow(Room room, Departure departure) {
		settle(room, room.succession(departure, registry::free));
	}

	private void settle(Room room, Succession succession) {
		switch (succession.getKind()) {
			case KEEP -> leaving.cancel(room.channel());
			case PASS -> rooms.handOver(room, succession.getHeir()).exceptionally(failure -> {
				log.warn("[Rooms] Could not pass room {} on to {}: {}", room.channel(), succession.getHeir(), failure.getMessage());
				return null;
			});
			case CLOSE -> rooms.close(room);
			case ASK -> leaving.ask(room, room.heirs(registry::free));
		}
	}
}
