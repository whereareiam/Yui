package me.whereareiam.yui.api.web;

import me.whereareiam.yui.api.exception.WebhookRefusedException;
import org.jetbrains.annotations.NotNull;

/**
 * Receives the webhooks an outside service sends to Yui, such as GitHub's. A plugin declares one as a bean, and Yui
 * serves it while the plugin runs, at {@code /webhooks/<server>/<plugin id>}, or
 * {@code /webhooks/<server>/<plugin id>/<path>} when it names a path. Nothing is served until {@code settings.yml}
 * names a {@code web.port}.
 *
 * <pre>{@code
 * @Component
 * public class GitHubReceiver implements WebhookReceiver {
 *     @Override
 *     public void receive(@NotNull WebhookRequest request) {
 *         if (!signature.matches(request)) throw new WebhookRefusedException(Reason.UNSIGNED, "Not GitHub's signature");
 *
 *         events.publish(request.getBody());
 *     }
 * }
 * }</pre>
 *
 * <p>Only {@code POST} requests reach a receiver. It runs on Yui's scheduler, and the request is answered with
 * {@code 202} once it returns, so it hands longer work on rather than doing it before it answers. A request it
 * declines throws {@link WebhookRefusedException}; anything else it throws is answered with {@code 500}.</p>
 */
public interface WebhookReceiver {
	/**
	 * @return the path below the plugin's, lower-case letters, digits and {@code -}; empty for the plugin's own
	 */
	default @NotNull String path() {
		return "";
	}

	/**
	 * @param request what the service sent
	 * @throws WebhookRefusedException when it declines the request
	 */
	void receive(@NotNull WebhookRequest request);
}
