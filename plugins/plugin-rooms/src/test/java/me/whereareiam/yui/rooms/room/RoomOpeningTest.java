package me.whereareiam.yui.rooms.room;

import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.conversation.InMemoryVoiceConversation;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Opening a room: a voice conversation of Rooms with the member as its owner, kept with its setup, which their next room
 * starts from, and its panel pinned in its chat; through a door, in the category of {@code rooms.yml}, or the door's
 * without one.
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

	@Test
	void aRoomOpenedThroughADoor_OpensInTheFilesCategory_WhereverTheDoorSits() {
		RoomsTestbed rooms = new RoomsTestbed(new RoomSettings(List.of(), CategoryRef.of("rooms"), null, null, null));

		assertEquals(CategoryRef.of("rooms"), category(enter(rooms, door("main"))));
	}

	@Test
	void aRoomOpenedThroughADoor_OpensInTheDoorsCategory_WithoutOneInTheFile() {
		assertEquals(CategoryRef.of("main"), category(enter(testbed, door("main"))));
	}

	private static Room enter(RoomsTestbed rooms, VoiceChannel door) {
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(OWNER);
		rooms.getOpening().entered(member, door);

		return rooms.getRegistry().ownedBy(OWNER).orElseThrow();
	}

	private static VoiceChannel door(String category) {
		Category parent = mock(Category.class);
		when(parent.getId()).thenReturn(category);
		VoiceChannel door = mock(VoiceChannel.class);
		when(door.getParentCategory()).thenReturn(parent);

		return door;
	}

	private static CategoryRef category(Room room) {
		return RoomsTestbed.voice(room).getOptions().getVoice().getCategory();
	}
}
