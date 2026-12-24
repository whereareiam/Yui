package me.whereareiam.yui.common.web;

import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookRequest;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps each running plugin's webhook handlers at their paths.
 */
class DefaultWebhookHandlersTest {
	private static final WebhookReceiver NOTHING = request -> { };

	private final DefaultWebhookHandlers handlers = new DefaultWebhookHandlers();

	@Test
	void aReceiver_IsAtItsPluginsPath_OrBelowIt_UntilItIsTakenAway() {
		WebhookReceiver own = request -> { };
		WebhookReceiver named = new Named("releases");

		Runnable undo = handlers.add("feeds-github", own);
		handlers.add("feeds-github", named);

		assertEquals(Optional.of(own), handlers.find("feeds-github"));
		assertEquals(Optional.of(named), handlers.find("feeds-github/releases"));

		undo.run();
		assertTrue(handlers.find("feeds-github").isEmpty());
	}

	@Test
	void aPathThatIsNoSegment_OrIsTakenAlready_IsRefused() {
		handlers.add("feeds-github", NOTHING);

		assertThrows(IllegalArgumentException.class, () -> handlers.add("feeds-github", new Named("../admin")));
		assertThrows(IllegalStateException.class, () -> handlers.add("feeds-github", NOTHING));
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
