package me.whereareiam.yui.rooms.action;

import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Only a room's owner may use the actions of its panel: anyone else is told who owns it, and a member without a room
 * that they own none.
 */
class OwnedRoomTest {
	private static final long OWNER = 10;
	private static final long GUEST = 11;

	private final RoomsTestbed testbed = new RoomsTestbed();
	private final OwnedRoom owned = new OwnedRoom(testbed.getRegistry());
	private final Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));

	@Test
	void theOwner_GetsTheRoomTheActionWasSetOffIn() {
		assertEquals(room.channel(), owned.of(context(OWNER, testbed.getChannel())).channel());
	}

	@Test
	void anyoneElse_IsToldWhoOwnsIt() {
		ActionRefusedException refused = assertThrows(ActionRefusedException.class, () -> owned.of(context(GUEST, testbed.getChannel())));

		assertEquals("rooms.rooms.problems.not-owner", refused.getReason().getKey());
	}

	@Test
	void elsewhere_TheOwnerGetsTheirOwnRoom_AndAMemberWithoutOneIsRefused() {
		MessageChannel elsewhere = mock(MessageChannel.class);
		when(elsewhere.getIdLong()).thenReturn(99L);

		assertEquals(room.channel(), owned.of(context(OWNER, elsewhere)).channel());
		ActionRefusedException refused = assertThrows(ActionRefusedException.class, () -> owned.of(context(GUEST, elsewhere)));
		assertEquals("rooms.rooms.problems.no-room", refused.getReason().getKey());
	}

	@Test
	void aMemberWhoIsNotTheOwner_ChangesNothing() {
		RecordingReplies replies = new RecordingReplies();
		MemberActions actions = new MemberActions(owned, testbed.getRooms(), replies);

		MemberActions.Picks owner = new MemberActions.Picks(List.of(OWNER));
		assertThrows(ActionRefusedException.class, () -> actions.kick(context(GUEST, testbed.getChannel()), owner));
		assertFalse(testbed.now(room).getKept().getBarred().contains(OWNER));
		assertEquals(List.of(), replies.recorded());
	}

	static ActionContext context(long member, MessageChannel channel) {
		return new ActionContext(RoomsTestbed.member(member), mock(IReplyCallback.class), channel, null, null);
	}
}
