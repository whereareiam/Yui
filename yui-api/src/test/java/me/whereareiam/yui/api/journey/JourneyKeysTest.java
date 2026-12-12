package me.whereareiam.yui.api.journey;

import me.whereareiam.yui.api.model.ComponentAttributes;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JourneyKeysTest {
	@Test
	void forSession_CarriesTheSessionAndWhoMayUseIt() {
		ComponentAttributes attributes = JourneyKeys.forSession("session-1", 42L);

		assertEquals("session-1", attributes.get(JourneyKeys.SESSION_ID).orElseThrow());
		assertTrue(attributes.check().isPresent());
	}
}
