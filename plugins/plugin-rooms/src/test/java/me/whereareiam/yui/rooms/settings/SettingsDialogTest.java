package me.whereareiam.yui.rooms.settings;

import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A room's Settings preview the setup the answers make, and apply it to the room for its owner alone.
 */
class SettingsDialogTest {
	private static final long OWNER = 10;
	private static final long GUEST = 11;

	private final RoomsTestbed testbed = new RoomsTestbed();
	private final Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 0));
	private final SettingsDraft draft = new SettingsDraft(room.channel(),
			Setup.first(Departure.CLOSE, 6).toBuilder().name("Ranked").build(),
			new SettingsChoices("Mira", Map.of(), List.of(), Map.of()));
	private final SettingsDialog dialog = new SettingsDialog(draft, List.of(), testbed.getRegistry(), testbed.getRooms(),
			testbed.getWords(), testbed.getView(), testbed.getTexts());

	@Test
	void thePreview_IsTheRoomWithTheAnswers() {
		assertEquals("rooms.rooms.name Ranked", dialog.preview(draft, RoomsTestbed.member(OWNER)).getTitle());
	}

	@Test
	void theOwner_AppliesTheAnswersToTheRoom() {
		dialog.confirm(draft, RoomsTestbed.member(OWNER)).join();

		assertEquals(draft.toSetup(), testbed.now(room).setup());
	}

	@Test
	void anyoneElse_AppliesNothing() {
		assertThrows(CompletionException.class, () -> dialog.confirm(draft, RoomsTestbed.member(GUEST)).join());
		assertEquals(Setup.first(Departure.PASS_ON, 0), testbed.now(room).setup());
	}
}
