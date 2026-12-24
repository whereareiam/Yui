package me.whereareiam.yui.identica.network;

import me.whereareiam.yui.identica.FakeInstance;
import me.whereareiam.yui.identica.IdenticaTestbed;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests what members read for a network.
 */
class NetworkNamesTest {
	private final IdenticaTestbed yui = new IdenticaTestbed(IdenticaTestbed.TWO_NETWORKS);

	@AfterEach
	void close() {
		yui.close();
	}

	@Test
	void aNetwork_IsCalledWhatItCallsItself_AlsoAfterARestartWithoutIt() {
		yui.instance("proxy-1").start().stop();
		assertEquals("Lantern Network", name("lantern"));

		yui.restart();

		assertEquals("Lantern Network", name("lantern"));
	}

	@Test
	void aNetworkThatChangesItsName_IsCalledByTheNewOne() {
		FakeInstance proxy = yui.instance("proxy-1").start();
		proxy.calling("Lighthouse").start();
		assertEquals("Lighthouse", name("lantern"));

		yui.restart();

		assertEquals("Lighthouse", name("lantern"));
	}

	@Test
	void aNetworkThatNeverConnected_IsCalledByItsId() {
		assertEquals("harbour", name("harbour"));
	}

	private String name(String network) {
		return yui.bean(NetworkNames.class).of(network);
	}
}
