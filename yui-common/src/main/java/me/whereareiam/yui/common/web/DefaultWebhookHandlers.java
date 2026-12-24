package me.whereareiam.yui.common.web;

import me.whereareiam.yui.api.web.WebhookHandler;
import me.whereareiam.yui.api.web.WebhookHandlers;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * The {@link WebhookHandler}s of the running plugins, by the path they are served at below {@code /webhooks/}:
 * {@code feeds-github} or {@code feeds-github/<path>}. {@link WebhookHandlersPart} adds a plugin's as it starts.
 */
@Component
public class DefaultWebhookHandlers implements WebhookHandlers {
	private static final Pattern SEGMENT = Pattern.compile("[a-z0-9-]*");

	private final Map<String, WebhookHandler> handlers = new ConcurrentHashMap<>();

	/**
	 * @param plugin  the id of the plugin the handler is of
	 * @param handler the handler
	 * @return removes it again
	 * @throws IllegalArgumentException when its path is not lower-case letters, digits and {@code -}
	 * @throws IllegalStateException    when another handler has its path
	 */
	@NotNull Runnable add(@NotNull String plugin, @NotNull WebhookHandler handler) {
		String path = handler.path();
		if (!SEGMENT.matcher(path).matches())
			throw new IllegalArgumentException("The webhook path " + path + " of " + plugin + " is not lower-case letters, digits and -");

		String full = path.isEmpty() ? plugin : plugin + "/" + path;
		if (handlers.putIfAbsent(full, handler) != null)
			throw new IllegalStateException("Two webhook handlers of " + plugin + " take /webhooks/" + full);

		return () -> handlers.remove(full, handler);
	}

	@Override
	public @NotNull Optional<WebhookHandler> find(@NotNull String path) {
		return Optional.ofNullable(handlers.get(path));
	}
}
