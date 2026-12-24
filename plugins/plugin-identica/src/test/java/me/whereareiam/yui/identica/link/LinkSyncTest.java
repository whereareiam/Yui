package me.whereareiam.yui.identica.link;

import me.whereareiam.yui.identica.FakeInstance;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.connection.model.NetworkEvent;
import me.whereareiam.yui.links.api.model.LinkTarget;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

import static me.whereareiam.yui.identica.IdenticaTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that Links is told who is linked.
 */
class LinkSyncTest {
	private static final LinkTarget LANTERN = LinkTarget.of("identica", "lantern");
	private static final String LINK = "\"user\":\"" + MEMBER + "\",\"account\":{\"id\":\"a\",\"name\":\"Mira\"}";
	private static final String NO_LINKS = "{\"status\":\"OK\",\"links\":[]}";

	private final IdenticaTestbed yui = new IdenticaTestbed();

	@AfterEach
	void close() {
		yui.close();
	}

	@Test
	void eachChange_IsPassedOn() {
		FakeInstance proxy = connected();

		proxy.tell("{\"type\":\"link.created\"," + LINK + "}");
		assertEquals(Map.of(MEMBER, Set.of("a")), yui.getLinks().of(LANTERN));

		proxy.tell("{\"type\":\"link.removed\"," + LINK + "}");
		assertEquals(Map.of(), yui.getLinks().of(LANTERN));
	}

	@Test
	void theListOfLinks_IsReadPageByPage() {
		settle(yui.instance("proxy-1").answering(message -> message.path("after").asText().isEmpty()
				? "{\"status\":\"OK\",\"links\":[{" + LINK + "}],\"next\":\"p2\"}"
				: "{\"status\":\"OK\",\"links\":[{\"user\":\"2\",\"account\":{\"id\":\"b\",\"name\":\"Moss\"}}]}").start());

		assertEquals(Map.of(MEMBER, Set.of("a"), 2L, Set.of("b")), yui.getLinks().of(LANTERN));
	}

	@Test
	void theLinks_AreAskedForEveryDay_AndAgainWhenNobodyAnswered() {
		FakeInstance proxy = yui.instance("proxy-1").start();
		yui.bean(LinkSync.class).start();
		yui.bean(LinkSync.class).onConnected(new NetworkEvent.Connected("lantern"));
		long before = proxy.asked().size();

		yui.pass(Duration.ofSeconds(10));
		proxy.answering(message -> NO_LINKS).start();
		yui.pass(Duration.ofSeconds(20));
		proxy.start();
		yui.pass(Duration.ofSeconds(20));
		proxy.start();
		yui.pass(Duration.ofSeconds(20));

		assertEquals(before + 1, proxy.asked().size());
		assertTrue(yui.getLinks().isTold(LANTERN));
	}

	private FakeInstance connected() {
		FakeInstance proxy = yui.instance("proxy-1").answering(message -> NO_LINKS).start();
		settle(proxy);

		return proxy;
	}

	// The instance connects before it holds a request, so the links are asked for within its first one.
	private void settle(FakeInstance proxy) {
		if (!proxy.isHeld()) proxy.start();
	}
}
