package me.whereareiam.yui.rooms.room;

import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * What a room's voice conversation opens with: only as a voice channel, in its category, letting in whom its rule names,
 * with its limit and name, never closing on quiet or after a while, and one room per member.
 */
class RoomOptionsTest {
	private static final long OWNER = 10;

	private final RoomsTestbed testbed = new RoomsTestbed();

	@Test
	void aRoom_OpensAsAVoiceChannelWithItsCategoryEntriesLimitAndName() {
		Setup setup = Setup.first(Departure.PASS_ON, 4).toBuilder().name("Ranked").admission(Admission.ROLES).roles(Set.of(100L)).build();
		KeptRoom room = KeptRoom.builder().setup(setup).build();

		ConversationOptions options = testbed.getOptions().of(room, OWNER, CategoryRef.of("rooms"));

		assertEquals(List.of(ConversationType.VOICE), options.getVia());
		assertEquals(CategoryRef.of("rooms"), options.getVoice().getCategory());
		assertEquals(testbed.getEntries().of(room), options.getVoice().getAccess());
		assertEquals(4, options.getVoice().getLimit());
		assertEquals("rooms.rooms.name Ranked", options.getTexts().getName());
	}

	@Test
	void aRoom_StaysWhileAnyoneIsInIt_AndAMemberOwnsOneAtATime() {
		KeptRoom room = KeptRoom.builder().setup(Setup.first(Departure.KEEP, 0)).build();

		ConversationOptions options = testbed.getOptions().of(room, OWNER, null);

		assertNull(options.getClose().getIdle());
		assertNull(options.getClose().getAfter());
		assertEquals(1, options.getLimit().getOpen());
		assertNull(options.getLimit().getCooldown());
		assertNull(options.getVoice().getEmpty());
		assertNull(options.getVoice().getCategory());
	}
}
