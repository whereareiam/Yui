package me.whereareiam.yui.rooms.panel;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * What a presets menu picked travels as its option's value and is read back the same.
 */
class PresetPickTest {
	@Test
	void eachPick_IsReadBackFromItsValue() {
		List<PresetPick> picks = List.of(PresetPick.load("Ranked: EU"), PresetPick.save(), PresetPick.delete(), PresetPick.forget("Duo"));

		picks.forEach(pick -> assertEquals(pick, PresetPick.of(pick.value())));
	}

	@Test
	void aValueNoOptionHas_IsRefused() {
		assertThrows(IllegalArgumentException.class, () -> PresetPick.of("load"));
		assertThrows(IllegalArgumentException.class, () -> PresetPick.of("save:Duo"));
		assertThrows(IllegalArgumentException.class, () -> PresetPick.of("rename:Duo"));
	}
}
