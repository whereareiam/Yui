package me.whereareiam.yui.rooms.settings.page;

import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.settings.SettingsChoices;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The page that picks what happens when a room's owner leaves.
 */
class DeparturePageTest {
	private final RoomsTestbed testbed = new RoomsTestbed();
	private final DeparturePage page = new DeparturePage(testbed.getTexts(), new PlainEmbeds(), testbed.getWords(),
			RoomsTestbed.provider(RoomSettings.class, RoomSettings.builder().build()));

	@Test
	void itOffersEachChoice_AndEachMemberInTheRoom() {
		Fluctlight user = RoomsTestbed.member(10);

		assertEquals(5, page.choices(draft(), user).size());
	}

	@Test
	void passingToAMember_NamesThemAsHeir_AndAnotherChoiceForgetsThem() {
		SettingsDraft draft = draft();

		page.chosen(draft, List.of(DeparturePage.TO + 11));
		assertEquals(Departure.PASS_TO, draft.toSetup().getDeparture());
		assertEquals(11, draft.toSetup().getHeir());

		page.chosen(draft, List.of(Departure.CLOSE.name()));
		assertEquals(Departure.CLOSE, draft.toSetup().getDeparture());
		assertEquals(0, draft.toSetup().getHeir());
	}

	private static SettingsDraft draft() {
		SettingsChoices choices = new SettingsChoices("Mira", Map.of(), List.of(), Map.of(11L, "Tomo"));

		return new SettingsDraft(50, Setup.first(Departure.PASS_ON, 0), choices);
	}
}
