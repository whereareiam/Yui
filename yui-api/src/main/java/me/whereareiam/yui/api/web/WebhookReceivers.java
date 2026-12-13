package me.whereareiam.yui.api.web;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * The {@link WebhookReceiver}s of the running plugins, by the path they are served at below {@code /webhooks/}. Yui
 * fills it as plugins start and stop; a receiver never adds itself.
 */
public interface WebhookReceivers {
	/**
	 * @param path the path below {@code /webhooks/}, such as {@code feeds-github} or {@code feeds-github/<path>}
	 * @return the receiver served there
	 */
	@NotNull Optional<WebhookReceiver> find(@NotNull String path);
}
