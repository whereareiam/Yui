package me.whereareiam.yui.common.web;

import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookRequest;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps each running plugin's webhook receivers at their paths.
 */
class DefaultWebhookReceiversTest {
	private final DefaultWebhookReceivers receivers = new DefaultWebhookReceivers();

	@Test
	void aReceiver_IsAtItsPluginsPath_OrBelowIt_UntilItIsTakenAway() {
		WebhookReceiver own = request -> { };
		WebhookReceiver named = new Named("releases");

		Runnable undo = receivers.add("feeds-github", own);
		receivers.add("feeds-github", named);

		assertEquals(Optional.of(own), receivers.find("feeds-github"));
		assertEquals(Optional.of(named), receivers.find("feeds-github/releases"));

		undo.run();
		assertTrue(receivers.find("feeds-github").isEmpty());
	}

	@Test
	void aPathThatIsNoSegment_OrIsTakenAlready_IsRefused() {
		receivers.add("feeds-github", request -> { });

		assertThrows(IllegalArgumentException.class, () -> receivers.add("feeds-github", new Named("../admin")));
		assertThrows(IllegalStateException.class, () -> receivers.add("feeds-github", request -> { }));
	}

	/**
	 * A receiver below its plugin's path.
	 */
	private record Named(String path) implements WebhookReceiver {
		@Override
		public void receive(WebhookRequest request) {
		}
	}
}
