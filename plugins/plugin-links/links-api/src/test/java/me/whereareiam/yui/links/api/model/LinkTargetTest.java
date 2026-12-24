package me.whereareiam.yui.links.api.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LinkTargetTest {
	@Test
	void aTarget_IsReadAsItIsWritten() {
		LinkTarget target = LinkTarget.parse("identica:lantern");

		assertEquals(LinkTarget.of("identica", "lantern"), target);
		assertEquals("identica:lantern", target.toString());
	}

	@Test
	void whatNamesNoPluginOrNoName_IsRefused() {
		for (String written : List.of("lantern", ":lantern", "identica:", "identica:lantern:two", "Identica:lantern"))
			assertThrows(IllegalArgumentException.class, () -> LinkTarget.parse(written), written);
	}
}
