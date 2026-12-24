package me.whereareiam.yui.identica.config;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.link.NetworkPanels;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdenticaSettingsTest {
	private static final MappedAtlas ATLAS = MappedAtlas.empty()
			.with("minecraft", DiscordKind.CHANNEL, 60);

	@Test
	void networks_AreReadWithTheirKeys() {
		IdenticaSettings settings = IdenticaTestbed.settings(IdenticaTestbed.TWO_NETWORKS, ATLAS);

		assertEquals(Set.of("lantern", "harbour"), settings.getNetworks().keySet());
		assertEquals(32, settings.network("lantern").orElseThrow().getKey().length);
		assertFalse(settings.network("harbour").orElseThrow().hasKey());
		assertEquals("https://mc-heads.net/avatar/{name}/96", settings.network("lantern").orElseThrow().getHead());
	}

	@Test
	void aShortOrMalformedKey_IsRefused_WithoutRepeatingIt() {
		for (String key : List.of("c2hvcnQ", "not base64!")) {
			RuntimeException refused = assertThrows(RuntimeException.class,
					() -> IdenticaTestbed.settings("networks: { lantern: { key: \"" + key + "\" } }", MappedAtlas.empty()));

			assertFalse(String.valueOf(refused.getMessage()).contains(key));
		}
	}

	@Test
	void aPanel_IsKept_ForEachNetworkWithAChannel() {
		try (IdenticaTestbed yui = new IdenticaTestbed(IdenticaTestbed.TWO_NETWORKS)) {
			yui.bean(NetworkPanels.class).keep();

			assertEquals(1, yui.getPanels().panels().size());
			assertTrue(yui.getPanels().panels().stream().allMatch(panel -> panel.getChannel() == 60 && panel.getControls().size() == 2));
		}
	}
}
