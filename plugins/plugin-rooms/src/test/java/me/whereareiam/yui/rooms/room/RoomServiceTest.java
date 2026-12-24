package me.whereareiam.yui.rooms.room;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.AccessRequirements;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.conversation.InMemoryVoiceConversation;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.Permission;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What an owner changes reaches the room's conversation: its name and limit, invited members as guests, kicked members
 * out and barred, the lock in its entries, and the owner's part on hand-over; and the panel shows it.
 */
class RoomServiceTest {
	private static final long OWNER = 10;
	private static final long FRIEND = 11;
	private static final long STRANGER = 12;

	private final RoomsTestbed testbed = new RoomsTestbed();
	private final Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));
	private final InMemoryVoiceConversation voice = RoomsTestbed.voice(room);

	@Test
	void aNewSetup_RenamesLimitsAndAdmits() {
		Setup setup = Setup.first(Departure.KEEP, 5).toBuilder().name("Ranked").admission(Admission.INVITED).visible(false).build();

		testbed.getRooms().apply(room, setup);

		assertEquals("rooms.rooms.name Ranked", voice.getName());
		assertEquals(5, voice.getLimit());
		assertTrue(voice.getAccess().isEmpty());
		assertEquals(setup, testbed.now(room).setup());
		assertEquals(List.of("room-" + RoomsTestbed.ROOM), testbed.getPanels().getRedrawn());
	}

	@Test
	void anOpenRoom_LetsInWhomItsCategoryDoes_AndFollowsItOnReload() {
		assertEquals(Requirements.none(), voice.getAccess().getFirst().getRequires());

		Requirements verified = AccessRequirements.of("role", List.of("verified"));
		testbed.category(new AccessEntry(AccessLevel.READ, verified, null, null));
		testbed.getRooms().reload();

		assertEquals(List.of(new AccessEntry(AccessLevel.VOICE, verified, null, null)), voice.getAccess());
	}

	@Test
	void invitedMembers_AreGuests_AndNoLongerBarred() {
		testbed.getRooms().kick(room, List.of(FRIEND));
		testbed.getRooms().invite(testbed.now(room), List.of(FRIEND, OWNER));

		assertEquals(Map.of(OWNER, Room.OWNER, FRIEND, Room.GUEST), voice.getPeople());
		assertTrue(testbed.now(room).getKept().getBarred().isEmpty());
	}

	@Test
	void kickedMembers_AreTakenOut_AndDeniedJoining() {
		testbed.getRooms().invite(room, List.of(STRANGER));
		testbed.getRooms().kick(testbed.now(room), List.of(STRANGER, OWNER));

		assertEquals(Map.of(OWNER, Room.OWNER), voice.getPeople());
		assertEquals(Set.of(STRANGER), testbed.now(room).getKept().getBarred());
		assertEquals(Set.of(Permission.VOICE_CONNECT), voice.getAccess().getLast().getDeny());
	}

	@Test
	void theLock_DropsTheRule_AndTheLockButtonUnlocks() {
		testbed.getRooms().toggleLock(room);

		assertTrue(testbed.now(room).getKept().isLocked());
		assertEquals(List.of(AccessLevel.READ), voice.getAccess().stream().map(AccessEntry::getLevel).toList());
		Panel panel = testbed.getPanels().getKept().get("room-" + RoomsTestbed.ROOM);
		ActionButton lock = assertInstanceOf(ActionButton.class, panel.getControls().get(1));
		assertNotNull(lock.getLabel());
	}

	@Test
	void handingOver_MovesTheOwnersPart_AndKeepsTheOldOwnerInvited() {
		Room named = testbed.now(room);
		testbed.getRooms().apply(named, named.setup().toBuilder().departure(Departure.PASS_TO).heir(FRIEND).build());

		testbed.getRooms().handOver(testbed.now(room), FRIEND).join();

		assertEquals(Map.of(FRIEND, Room.OWNER, OWNER, Room.GUEST), voice.getPeople());
		assertEquals(FRIEND, testbed.now(room).owner());
		assertEquals(0, testbed.now(room).setup().getHeir());
	}

	@Test
	void aClosedRoom_LosesItsPanel_AndIsForgotten() {
		testbed.getRooms().close(room);
		testbed.getRooms().closed(room.channel());

		assertFalse(voice.isOpen());
		assertTrue(testbed.getPanels().getKept().isEmpty());
		assertTrue(testbed.getRegistry().stored().isEmpty());
	}
}
