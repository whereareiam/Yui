package me.whereareiam.yui.rooms.action;

import com.fasterxml.jackson.databind.ObjectMapper;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.panel.PresetPick;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The presets menu of a room's panel: saving the room's setup by the name its form gave, up to the most, loading one
 * into the room, and deleting one, the panel's menu listing them as they are.
 */
class PresetActionTest {
	private static final long OWNER = 10;

	private static final RoomSettings ONE_PRESET = new RoomSettings(null, null, null, null, 1);

	private final RoomsTestbed testbed = new RoomsTestbed(ONE_PRESET);
	private final RecordingReplies replies = new RecordingReplies();
	private final PresetAction action = new PresetAction(new OwnedRoom(testbed.getRegistry()), testbed.getRooms(), testbed.getPanel(),
			testbed.getSetups(), replies, new KeyTextService(), RoomsTestbed.provider(RoomSettings.class, ONE_PRESET));
	private final Room room = testbed.open(OWNER, Setup.first(Departure.PASS_ON, 4));

	@Test
	void theFormsName_SavesTheSetup_AndThePanelListsIt() {
		action.preset(OwnedRoomTest.context(OWNER, testbed.getChannel()), new PresetAction.Input(null, "Duo"));

		assertEquals(Setup.first(Departure.PASS_ON, 4), testbed.getSetups().preset(OWNER, "duo").orElseThrow().getSetup());
		assertEquals(List.of(PresetPick.load("Duo").value(), PresetPick.save().value(), PresetPick.delete().value()), menu());
		assertEquals(List.of("success rooms.panel.presets.saved"), replies.recorded());
	}

	@Test
	void savingMoreThanTheMost_IsRefused() {
		action.preset(OwnedRoomTest.context(OWNER, testbed.getChannel()), new PresetAction.Input(null, "Duo"));

		assertThrows(ActionRefusedException.class,
				() -> action.preset(OwnedRoomTest.context(OWNER, testbed.getChannel()), new PresetAction.Input(null, "Squad")));
	}

	@Test
	void loading_GivesTheRoomThePresetsSetup() {
		Setup duo = Setup.first(Departure.CLOSE, 2);
		testbed.getSetups().save(OWNER, "Duo", duo, 1);

		action.preset(OwnedRoomTest.context(OWNER, testbed.getChannel()), new PresetAction.Input(PresetPick.load("Duo"), null));

		assertEquals(duo, testbed.now(room).setup());
	}

	@Test
	void forgetting_DeletesThePreset() {
		testbed.getSetups().save(OWNER, "Duo", Setup.first(Departure.CLOSE, 2), 1);

		action.preset(OwnedRoomTest.context(OWNER, testbed.getChannel()), new PresetAction.Input(PresetPick.forget("Duo"), null));

		assertEquals(List.of(), testbed.getSetups().presets(OWNER));
		assertEquals(List.of(PresetPick.save().value()), menu());
	}

	@Test
	void itsInput_IsReadFromTheMenusValue_OrTheFormsName() {
		ObjectMapper mapper = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty).mapper();

		assertEquals(PresetPick.load("Duo"), mapper.convertValue(Map.of("pick", "load:Duo"), PresetAction.Input.class).getPick());
		assertEquals("Duo", mapper.convertValue(Map.of("name", "Duo"), PresetAction.Input.class).getName());
	}

	private List<String> menu() {
		Panel panel = testbed.getPanels().getKept().get("room-" + RoomsTestbed.ROOM);
		ActionMenu presets = assertInstanceOf(ActionMenu.class, panel.getControls().getLast());

		return presets.getOptions().stream().map(ActionMenu.Option::getValue).toList();
	}
}
