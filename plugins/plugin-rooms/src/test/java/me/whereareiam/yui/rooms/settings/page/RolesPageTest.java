package me.whereareiam.yui.rooms.settings.page;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.settings.SettingsChoices;
import me.whereareiam.yui.rooms.settings.SettingsDraft;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The page that picks a room's roles, which applies only to a room limited to roles.
 */
class RolesPageTest {
	private final RolesPage page = new RolesPage(new KeyTextService(), new PlainEmbeds());

	@Test
	void itApplies_OnlyToARoomLimitedToRoles() {
		SettingsDraft draft = draft();
		assertFalse(page.applies(draft));

		draft.change(setup -> setup.admission(Admission.ROLES));
		assertTrue(page.applies(draft));
	}

	@Test
	void itTakesAnyOfTheOwnersRoles_AndNeedsOne() {
		SettingsDraft draft = draft();
		assertEquals(2, page.most(draft));
		assertFalse(page.complete(draft));

		page.chosen(draft, List.of("100", "101"));
		assertEquals(Set.of(100L, 101L), draft.getSetup().getRoles());
		assertTrue(page.complete(draft));
	}

	private static SettingsDraft draft() {
		SettingsChoices choices = new SettingsChoices("Mira", Map.of(100L, "Gamers", 101L, "VIP"), List.of(), Map.of());
		return new SettingsDraft(50, Setup.first(Departure.PASS_ON, 0), choices);
	}
}
