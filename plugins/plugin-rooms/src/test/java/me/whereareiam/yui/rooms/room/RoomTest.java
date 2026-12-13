package me.whereareiam.yui.rooms.room;

import me.whereareiam.yui.api.conversation.InMemoryVoiceConversation;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.model.Succession;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A room as its conversation and Rooms' setup make it: its owner and who is in it, and what happens when its owner
 * leaves.
 */
class RoomTest {
	private static final long OWNER = 10;
	private static final long FIRST = 11;
	private static final long SECOND = 12;

	private final RoomsTestbed testbed = new RoomsTestbed();

	@Test
	void itsOwner_IsWhoHasTheOwnersPart() {
		Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));

		assertEquals(OWNER, room.owner());
		assertTrue(room.invited().isEmpty());
	}

	@Test
	void passOn_GoesToWhoeverIsInItLongest() {
		assertEquals(Succession.passTo(FIRST), withOwnerGone(Departure.PASS_ON).succession(Departure.PASS_ON, member -> true));
	}

	@Test
	void passOn_SkipsMembersWhoOwnARoom() {
		Room room = withOwnerGone(Departure.PASS_ON);

		assertEquals(Succession.passTo(SECOND), room.succession(Departure.PASS_ON, member -> member != FIRST));
	}

	@Test
	void passOn_WithNobodyFree_KeepsTheRoomTheOwners() {
		assertEquals(Succession.keep(), withOwnerGone(Departure.PASS_ON).succession(Departure.PASS_ON, member -> false));
	}

	@Test
	void passTo_GoesToTheNamedMemberWhenTheyAreIn() {
		Room room = withOwnerGone(Setup.first(Departure.PASS_TO, 0).toBuilder().heir(SECOND).build());

		assertEquals(Succession.passTo(SECOND), room.succession(Departure.PASS_TO, member -> true));
	}

	@Test
	void passTo_PassesOnWhenTheNamedMemberIsNotIn() {
		Room room = withOwnerGone(Setup.first(Departure.PASS_TO, 0).toBuilder().heir(99).build());

		assertEquals(Succession.passTo(FIRST), room.succession(Departure.PASS_TO, member -> true));
	}

	@Test
	void keepCloseAndAsk_AreWhatTheRuleSays() {
		Room room = withOwnerGone(Departure.KEEP);

		assertEquals(Succession.keep(), room.succession(Departure.KEEP, member -> true));
		assertEquals(Succession.close(), room.succession(Departure.CLOSE, member -> true));
		assertEquals(Succession.ask(), room.succession(Departure.ASK, member -> true));
	}

	@Test
	void theOwnerIsAway_OnlyWhileOthersAreIn() {
		Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));
		InMemoryVoiceConversation voice = RoomsTestbed.voice(room);
		assertFalse(room.ownerAway());

		voice.join(FIRST);
		assertTrue(room.ownerAway());

		voice.join(OWNER);
		assertFalse(room.ownerAway());
	}

	private Room withOwnerGone(Departure departure) {
		return withOwnerGone(Setup.first(departure, 0));
	}

	private Room withOwnerGone(Setup setup) {
		Room room = testbed.open(OWNER, setup);
		InMemoryVoiceConversation voice = RoomsTestbed.voice(room);
		voice.join(OWNER);
		voice.join(FIRST);
		voice.join(SECOND);
		voice.leave(OWNER);

		return room;
	}
}
