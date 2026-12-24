package me.whereareiam.yui.api.web;

import org.jetbrains.annotations.NotNull;

/**
 * Takes the requests an outside service sends to one path of a plugin's: a {@link WebhookReceiver}, which is told of an
 * event and answers nothing, or a {@link WebhookResponder}, which answers. A plugin declares either as a bean, and Yui
 * serves it while the plugin runs, at {@code /webhooks/<server>/<plugin id>}, or
 * {@code /webhooks/<server>/<plugin id>/<path>} when it names a path. Each server of Yui's has addresses of its own.
 * Nothing is served until {@code settings.yml} names a {@code web.port}.
 */
public sealed interface WebhookHandler permits WebhookReceiver, WebhookResponder {
	/**
	 * @return the path below the plugin's, lower-case letters, digits and {@code -}; empty for the plugin's own
	 */
	default @NotNull String path() {
		return "";
	}
}
