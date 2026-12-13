package me.whereareiam.yui.rooms.settings.page;

import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.settings.SettingsChoices;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The page that names a room and sets its limit.
 */
class NamePageTest {
	private final RoomsTestbed testbed = new RoomsTestbed();
	private final NamePage page = new NamePage(testbed.getTexts(), new PlainEmbeds(), testbed.getWords());

	@Test
	void theName_IsTrimmed_AndABlankOneIsTheOwners() {
		SettingsDraft draft = draft();

		page.answered(draft, Map.of(NamePage.NAME, "  Ranked  ", NamePage.LIMIT, "4"));
		assertEquals("Ranked", draft.getSetup().getName());
		assertEquals(4, draft.getSetup().getLimit());

		page.answered(draft, Map.of(NamePage.NAME, " ", NamePage.LIMIT, "0"));
		assertNull(draft.getSetup().getName());
	}

	@Test
	void aLimitDiscordDoesNotTake_KeepsThePageFromGoingOn() {
		SettingsDraft draft = draft();

		page.answered(draft, Map.of(NamePage.LIMIT, "120"));
		assertFalse(page.complete(draft));
		assertEquals(0, draft.getSetup().getLimit());

		page.answered(draft, Map.of(NamePage.LIMIT, "7"));
		assertTrue(page.complete(draft));
		assertEquals(7, draft.getSetup().getLimit());
	}

	private static SettingsDraft draft() {
		return new SettingsDraft(50, Setup.first(Departure.PASS_ON, 0), new SettingsChoices("Mira", Map.of(), List.of(), Map.of()));
	}
}
