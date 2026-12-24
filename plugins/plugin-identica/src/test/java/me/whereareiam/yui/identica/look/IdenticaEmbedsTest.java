package me.whereareiam.yui.identica.look;

import me.whereareiam.yui.identica.IdenticaPlugin;
import me.whereareiam.yui.identica.IdenticaTestbed;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static me.whereareiam.yui.identica.IdenticaTestbed.MEMBER;
import static me.whereareiam.yui.identica.IdenticaTestbed.ONE_NETWORK;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the embeds {@code settings.yml} chooses for Identica's messages.
 */
class IdenticaEmbedsTest {
	private static final Map<String, String> VALUES = Map.of("account", "Mira", "network", "Lantern", "at", "now");

	@Test
	void withoutAChoice_EachMessageHasAKindOfYuis() {
		try (IdenticaTestbed yui = new IdenticaTestbed()) {
			assertDoesNotThrow(() -> check(yui));
			assertEquals(yui.getTexts().getEmbeds().success().setTitle("Any").build().getColorRaw(), confirmed(yui).getColorRaw());
			assertEquals("Own title", confirmed(yui).getTitle());
		}
	}

	@Test
	void anEmbedWrittenInPlace_WinsWhereItSaysSomething() {
		try (IdenticaTestbed yui = new IdenticaTestbed(choosing("{ extends: info, title: \"{account} on {network}\" }"))) {
			assertDoesNotThrow(() -> check(yui));
			assertEquals("Mira on Lantern", confirmed(yui).getTitle());
			assertEquals("Own text", confirmed(yui).getDescription());
		}
	}

	@Test
	void aValueTheMessageNeverGives_IsAFaultOfItsSetting() {
		try (IdenticaTestbed yui = new IdenticaTestbed(choosing("{ extends: info, title: \"{code}\" }"))) {
			String fault = assertThrows(IllegalStateException.class, () -> check(yui)).getMessage();

			assertTrue(fault.startsWith("plugins/identica/settings.yml: embeds.login.confirmed: "), fault);
		}
	}

	private static String choosing(String confirmed) {
		return ONE_NETWORK + """
				embeds:
				  account: { overview: primary, blocked: error, password: warning }
				  login: { question: warning, refused: error, confirmed: %s }
				""".formatted(confirmed);
	}

	private static void check(IdenticaTestbed yui) {
		yui.getTexts().getEmbeds().add(IdenticaPlugin.ID, Map.of(), List.of(yui.bean(IdenticaEmbeds.class)));
	}

	private static MessageEmbed confirmed(IdenticaTestbed yui) {
		EmbedBuilder own = new EmbedBuilder().setTitle("Own title").setDescription("Own text");

		return yui.bean(IdenticaEmbeds.class).draw(IdenticaEmbeds.Kind.CONFIRMED, own, VALUES, MEMBER);
	}
}
