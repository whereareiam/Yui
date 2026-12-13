package me.whereareiam.yui.rooms.room;

import me.whereareiam.yui.api.conversation.InMemoryVoiceConversation;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Opening a room: a voice conversation of Rooms with the member as its owner, kept with its setup, which their next room
 * starts from, and its panel pinned in its chat.
 */
class RoomOpeningTest {
	private static final long OWNER = 10;

	private final RoomsTestbed testbed = new RoomsTestbed();

	@Test
	void aRoom_IsAVoiceConversationOfItsOwner() {
		Room room = testbed.open(OWNER, Setup.first(Departure.KEEP, 3));
		InMemoryVoiceConversation voice = RoomsTestbed.voice(room);

		assertEquals(Rooms.ID, voice.getPurpose());
		assertEquals(Map.of(OWNER, Room.OWNER), voice.getPeople());
		assertEquals(3, voice.getLimit());
		assertTrue(testbed.getPanels().getKept().containsKey("room-" + RoomsTestbed.ROOM));
	}

	@Test
	void theSetup_IsWhatTheNextRoomStartsFrom() {
		Setup setup = Setup.first(Departure.CLOSE, 7);
		testbed.open(OWNER, setup);

		assertEquals(setup, testbed.getOpening().start(OWNER));
	}

	@Test
	void aFirstRoom_StartsFromTheServersDefaults() {
		assertEquals(Setup.first(new RoomSettings().getDefaults().getLeaving(), 0), testbed.getOpening().start(OWNER));
	}

	@Test
	void aMemberWithARoom_GetsTheirRoomAgain() {
		Room room = testbed.open(OWNER, Setup.first(Departure.KEEP, 0));

		assertSame(room.getConversation(), testbed.open(OWNER, Setup.first(Departure.CLOSE, 0)).getConversation());
	}
}
