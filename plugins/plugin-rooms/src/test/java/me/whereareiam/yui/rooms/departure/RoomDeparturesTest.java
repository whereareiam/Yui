package me.whereareiam.yui.rooms.departure;

import me.whereareiam.yui.api.conversation.InMemoryVoiceConversation;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceJoinedEvent;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceLeftEvent;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An owner leaving their room while others stay: the room stays theirs, passes on to whoever is in it longest and owns
 * no room, closes, or Yui asks them in a prompt only they may answer, with a menu of whom to pass it to, whose default
 * is the server's.
 */
class RoomDeparturesTest {
	private static final long OWNER = 10;
	private static final long FIRST = 11;
	private static final long SECOND = 12;
	private static final String ASKED = "leaving." + RoomsTestbed.ROOM;

	private final RoomsTestbed testbed = new RoomsTestbed();

	@Test
	void passOn_GivesTheRoomToWhoeverIsInItLongest() {
		Room room = left(Departure.PASS_ON);

		assertEquals(FIRST, testbed.now(room).owner());
	}

	@Test
	void passOn_SkipsAMemberWhoOwnsARoom() {
		Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));
		KeptRoom other = KeptRoom.builder().setup(Setup.first(Departure.KEEP, 0)).build();
		testbed.getConversations().open(Rooms.ID, Map.of(FIRST, Room.OWNER), testbed.getOptions().of(other, FIRST, null)).join();

		leave(testbed, room);

		assertEquals(SECOND, testbed.now(room).owner());
	}

	@Test
	void keep_LeavesTheRoomTheOwners() {
		assertEquals(OWNER, testbed.now(left(Departure.KEEP)).owner());
	}

	@Test
	void close_ClosesTheRoom() {
		Room room = left(Departure.CLOSE);

		assertFalse(room.getConversation().isOpen());
	}

	@Test
	void anOwnerLeavingAnEmptyRoom_ChangesNothing() {
		Room room = testbed.open(OWNER, Setup.first(Departure.CLOSE, 0));
		InMemoryVoiceConversation voice = RoomsTestbed.voice(room);
		voice.join(OWNER);
		voice.leave(OWNER);

		testbed.getDepartures().onLeft(new ConversationVoiceLeftEvent(voice, OWNER));

		assertTrue(voice.isOpen());
	}

	@Test
	void ask_PromptsTheOwnerAlone_WithTheServersDefaultWhenUnanswered() {
		left(Departure.ASK);

		Prompt prompt = testbed.getPrompts().find(ASKED).orElseThrow();
		assertEquals(Answerers.members(List.of(OWNER)), prompt.getQuestion().getAnswerers());
		assertEquals(List.of(LeavingPrompt.KEEP, LeavingPrompt.PASS_ON, LeavingPrompt.CLOSE, LeavingPrompt.PASS_TO),
				prompt.getQuestion().getAnswers().stream().map(Prompt.Answer::getAction).toList());
		assertEquals(LeavingPrompt.UNANSWERED, prompt.getDefaultAction());
		assertEquals(RoomsTestbed.NOON.plus(Duration.ofMinutes(2)), prompt.getDueAt());
	}

	@Test
	void ask_OffersTheMembersInTheRoomInTheOrderTheyCame_ButNotOneWhoOwnsARoom() {
		Room room = testbed.open(OWNER, Setup.first(Departure.ASK, 0));
		KeptRoom other = KeptRoom.builder().setup(Setup.first(Departure.KEEP, 0)).build();
		testbed.getConversations().open(Rooms.ID, Map.of(FIRST, Room.OWNER), testbed.getOptions().of(other, FIRST, null)).join();
		leave(testbed, room);

		Prompt.Answer.Menu menu = (Prompt.Answer.Menu) testbed.getPrompts().find(ASKED).orElseThrow().getQuestion().getAnswers().getLast();
		assertEquals(List.of(Long.toString(SECOND)), menu.getOptions().stream().map(Prompt.Answer.Option::getValue).toList());
	}

	@Test
	void anOwnerWhoPicksAMember_PassesTheRoomToThem() {
		Room room = left(Departure.ASK);

		testbed.getDepartures().passedTo(room.channel(), SECOND);

		assertEquals(SECOND, testbed.now(room).owner());
	}

	@Test
	void aPickedMemberWhoLeftMeanwhile_PassesTheRoomOn() {
		Room room = left(Departure.ASK);
		RoomsTestbed.voice(room).leave(SECOND);

		testbed.getDepartures().passedTo(room.channel(), SECOND);

		assertEquals(FIRST, testbed.now(room).owner());
	}

	@Test
	void anUnansweredOwner_GetsTheServersDefault() {
		Room room = left(Departure.ASK);

		testbed.getDepartures().unanswered(room.channel());

		assertEquals(FIRST, testbed.now(room).owner());
	}

	@Test
	void anOwnerWhoAnswersClose_ClosesTheRoom() {
		Room room = left(Departure.ASK);

		testbed.getDepartures().answered(room.channel(), Departure.CLOSE);

		assertFalse(room.getConversation().isOpen());
	}

	@Test
	void anOwnerComingBack_IsNoLongerAsked() {
		Room room = left(Departure.ASK);
		RoomsTestbed.voice(room).join(OWNER);

		testbed.getDepartures().onJoined(new ConversationVoiceJoinedEvent(room.getConversation(), OWNER));

		assertTrue(testbed.getPrompts().find(ASKED).isEmpty());
	}

	@Test
	void aServerThatAsksToo_PassesOnWhenUnanswered() {
		RoomsTestbed asking = new RoomsTestbed(new RoomSettings(null, null, new RoomSettings.Defaults(0, Departure.ASK), null, null));
		Room room = left(asking, Departure.ASK);

		asking.getDepartures().unanswered(room.channel());

		assertEquals(FIRST, asking.now(room).owner());
	}

	private Room left(Departure departure) {
		return left(testbed, departure);
	}

	private static Room left(RoomsTestbed testbed, Departure departure) {
		return leave(testbed, testbed.open(OWNER, Setup.first(departure, 0)));
	}

	// The owner, first and second came in that order, and the owner left.
	private static Room leave(RoomsTestbed testbed, Room room) {
		InMemoryVoiceConversation voice = RoomsTestbed.voice(room);
		voice.join(OWNER);
		voice.join(FIRST);
		voice.join(SECOND);
		voice.leave(OWNER);
		testbed.getDepartures().onLeft(new ConversationVoiceLeftEvent(voice, OWNER));

		return room;
	}
}
