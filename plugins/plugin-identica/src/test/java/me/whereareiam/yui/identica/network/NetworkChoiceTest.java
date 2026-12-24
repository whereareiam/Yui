package me.whereareiam.yui.identica.network;

import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.message.GeneratedNetworkMessages;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests which network a button is about.
 */
class NetworkChoiceTest {
	@Test
	void aButton_MayLeaveTheNetworkOut_WhileThereIsOne() {
		try (IdenticaTestbed one = new IdenticaTestbed(); IdenticaTestbed two = new IdenticaTestbed(IdenticaTestbed.TWO_NETWORKS)) {
			assertEquals("lantern", one.bean(NetworkChoice.class).of(new NetworkInput(null)));
			assertEquals("harbour", two.bean(NetworkChoice.class).of(new NetworkInput("harbour")));
			assertThrows(ActionRefusedException.class, () -> two.bean(NetworkChoice.class).of(new NetworkInput(null)));
			assertThrows(ActionRefusedException.class, () -> one.bean(NetworkChoice.class).of(new NetworkInput("gone")));
		}
	}

	@Test
	void aButtonWithoutANetwork_NamesThemAll() {
		try (IdenticaTestbed two = new IdenticaTestbed(IdenticaTestbed.TWO_NETWORKS)) {
			two.instance("proxy-1").start();

			ActionRefusedException refused = assertThrows(ActionRefusedException.class,
					() -> two.bean(NetworkChoice.class).of(new NetworkInput(null)));

			assertEquals(new GeneratedNetworkMessages().problem().whichOne("Lantern Network, harbour"), refused.getReason());
		}
	}
}
