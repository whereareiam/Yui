package me.whereareiam.yui.common.web;

import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookReceivers;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * The {@link WebhookReceiver}s of the running plugins, by the path they are served at below {@code /webhooks/}:
 * {@code feeds-github} or {@code feeds-github/<path>}. {@link WebhookReceiversPart} adds a plugin's as it starts.
 */
@Component
public class DefaultWebhookReceivers implements WebhookReceivers {
	private static final Pattern SEGMENT = Pattern.compile("[a-z0-9-]*");

	private final Map<String, WebhookReceiver> receivers = new ConcurrentHashMap<>();

	/**
	 * @param plugin   the id of the plugin the receiver is of
	 * @param receiver the receiver
	 * @return removes it again
	 * @throws IllegalArgumentException when its path is not lower-case letters, digits and {@code -}
	 * @throws IllegalStateException    when another receiver has its path
	 */
	@NotNull Runnable add(@NotNull String plugin, @NotNull WebhookReceiver receiver) {
		String path = receiver.path();
		if (!SEGMENT.matcher(path).matches())
			throw new IllegalArgumentException("The webhook path " + path + " of " + plugin + " is not lower-case letters, digits and -");

		String full = path.isEmpty() ? plugin : plugin + "/" + path;
		if (receivers.putIfAbsent(full, receiver) != null)
			throw new IllegalStateException("Two webhook receivers of " + plugin + " take /webhooks/" + full);

		return () -> receivers.remove(full, receiver);
	}

	@Override
	public @NotNull Optional<WebhookReceiver> find(@NotNull String path) {
		return Optional.ofNullable(receivers.get(path));
	}
}
