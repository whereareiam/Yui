package me.whereareiam.yui.api.web;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * The {@link WebhookHandler}s of the running plugins, by the path they are served at below {@code /webhooks/}. Yui
 * fills it as plugins start and stop; a handler never adds itself.
 */
public interface WebhookHandlers {
	/**
	 * @param path the path below {@code /webhooks/}, such as {@code feeds-github} or {@code feeds-github/<path>}
	 * @return the handler served there
	 */
	@NotNull Optional<WebhookHandler> find(@NotNull String path);
}
