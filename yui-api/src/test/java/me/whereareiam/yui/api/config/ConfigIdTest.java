package me.whereareiam.yui.api.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigIdTest {
	@Test
	void lowerCaseLettersDigitsAndHyphens_AreAnId() {
		assertEquals("winter-event2", ConfigId.of("winter-event2").toString());
		assertEquals(ConfigId.of("faq"), ConfigId.of("faq"));
		assertTrue(ConfigId.isValid("2fa"));
	}

	@Test
	void anythingElse_IsRefused() {
		assertFalse(ConfigId.isValid("Winter"));
		assertFalse(ConfigId.isValid("-winter"));
		assertFalse(ConfigId.isValid("winter_event"));
		assertFalse(ConfigId.isValid(""));

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> ConfigId.of("Winter"));
		assertEquals("'Winter' is no id: " + ConfigId.RULE, refused.getMessage());
	}
}
