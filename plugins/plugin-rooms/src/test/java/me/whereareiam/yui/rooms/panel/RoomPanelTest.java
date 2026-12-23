package me.whereareiam.yui.rooms.panel;

import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.panel.type.PanelKind;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/**
 * A room's panel is pinned in the room's chat, draws the room as it is, and its controls set off Rooms' actions.
 */
class RoomPanelTest {
	private static final long OWNER = 10;

	private final RoomsTestbed testbed = new RoomsTestbed();
	private final Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));

	@Test
	void itIsPinnedInTheRoom_WithRoomsActions() {
		Panel panel = testbed.getPanels().getKept().get("room-" + RoomsTestbed.ROOM);

		assertEquals(RoomsTestbed.ROOM, panel.getChannel());
		assertEquals(PanelKind.PINNED, panel.getPlacement().getKind());
		assertEquals(List.of("rooms:settings", "rooms:lock", "rooms:invite", "rooms:kick", "rooms:hand-over", "rooms:preset"),
				panel.getControls().stream().map(ActionControl::getAction).toList());
		assertEquals(1, assertInstanceOf(ActionPicker.class, panel.getControls().get(4)).getMax());
	}

	@Test
	void itDrawsTheRoomAsItIsNow() {
		Panel panel = testbed.getPanels().getKept().get("room-" + RoomsTestbed.ROOM);
		testbed.getRooms().apply(room, Setup.first(Departure.PASS_ON, 0).toBuilder().name("Ranked").build());

		PanelDrawing drawing = assertInstanceOf(PanelDrawing.class, panel.getContent());
		assertEquals("rooms.rooms.name Ranked", drawing.draw().getFirst().getTitle());
	}
}
