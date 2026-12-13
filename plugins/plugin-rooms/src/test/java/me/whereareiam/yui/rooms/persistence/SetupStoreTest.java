package me.whereareiam.yui.rooms.persistence;

import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.Preset;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What members keep of their setups: the last one and their presets.
 */
class SetupStoreTest {
	private static final long MEMBER = 10;

	private final SetupStore setups = new RoomsTestbed().getSetups();

	@Test
	void theLastSetup_IsWhatTheNextRoomStartsFrom() {
		Setup setup = Setup.first(Departure.KEEP, 2).toBuilder().admission(Admission.ROLES).roles(Set.of(100L, 101L)).build();
		setups.remember(MEMBER, setup);

		assertEquals(setup, setups.last(MEMBER).orElseThrow());
	}

	@Test
	void presets_AreKeptUpToTheMost_AndOneOfTheSameNameIsReplaced() {
		Setup two = Setup.first(Departure.KEEP, 2);
		Setup five = Setup.first(Departure.KEEP, 5);

		assertTrue(setups.save(MEMBER, "Duo", two, 2));
		assertTrue(setups.save(MEMBER, "Squad", five, 2));
		assertFalse(setups.save(MEMBER, "Third", five, 2));
		assertTrue(setups.save(MEMBER, "duo", five, 2));

		List<String> names = setups.presets(MEMBER).stream().map(Preset::getName).sorted().toList();
		assertEquals(List.of("Squad", "duo"), names);
		assertEquals(5, setups.preset(MEMBER, "DUO").orElseThrow().getSetup().getLimit());
	}

	@Test
	void aPreset_DoesNotKeepAnHeir() {
		Setup setup = Setup.first(Departure.PASS_TO, 0).toBuilder().heir(11).build();
		setups.save(MEMBER, "Mine", setup, 5);

		assertEquals(0, setups.preset(MEMBER, "Mine").orElseThrow().getSetup().getHeir());
	}

	@Test
	void aDeletedPreset_IsGone() {
		setups.save(MEMBER, "Mine", Setup.first(Departure.KEEP, 0), 5);
		setups.delete(MEMBER, "Mine");

		assertTrue(setups.presets(MEMBER).isEmpty());
	}
}
