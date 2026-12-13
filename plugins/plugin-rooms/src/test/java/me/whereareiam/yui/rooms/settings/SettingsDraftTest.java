package me.whereareiam.yui.rooms.settings;

import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The setup a room's Settings make: only what its rule uses.
 */
class SettingsDraftTest {
	@Test
	void rolesAndLanguages_StayWhileTheOwnerTriesAnotherRule_ButTheSetupKeepsOnlyItsRules() {
		SettingsDraft draft = draft();
		draft.change(setup -> setup.admission(Admission.ROLES).roles(Set.of(100L)).languages(Set.of(DiscordLocale.GERMAN)).visible(false));

		Setup roles = draft.toSetup();
		assertEquals(Set.of(100L), roles.getRoles());
		assertTrue(roles.getLanguages().isEmpty());
		assertFalse(roles.isVisible());

		draft.change(setup -> setup.admission(Admission.LANGUAGES));
		assertEquals(Set.of(DiscordLocale.GERMAN), draft.toSetup().getLanguages());
		assertEquals(Set.of(100L), draft.getSetup().getRoles());
	}

	@Test
	void aRoomForEveryone_IsSeenByEveryone() {
		SettingsDraft draft = draft();
		draft.change(setup -> setup.visible(false));

		assertTrue(draft.toSetup().isVisible());
	}

	@Test
	void anHeir_IsKeptOnlyWhenTheRoomPassesToThem() {
		SettingsDraft draft = draft();
		draft.change(setup -> setup.departure(Departure.CLOSE).heir(11));

		assertEquals(0, draft.toSetup().getHeir());
	}

	static SettingsDraft draft() {
		SettingsChoices choices = new SettingsChoices("Mira", Map.of(100L, "Gamers", 101L, "VIP"),
				List.of(DiscordLocale.GERMAN, DiscordLocale.POLISH), Map.of(11L, "Tomo"));

		return new SettingsDraft(50, Setup.first(Departure.PASS_ON, 0), choices);
	}
}
