package me.whereareiam.yui.installation.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookReceivers;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * The webhook receivers of every server, each below its server's name: {@code friends/feeds-github} is the receiver
 * {@code feeds-github} of the server {@code friends}.
 */
@Component
@RequiredArgsConstructor
public class ServerWebhooks implements WebhookReceivers {
	private final @NotNull RunningServers servers;

	@Override
	public @NotNull Optional<WebhookReceiver> find(@NotNull String path) {
		int end = path.indexOf('/');
		if (end < 0) return Optional.empty();

		String server = path.substring(0, end);

		return servers.all().stream()
				.filter(space -> space.server().getName().equals(server))
				.findFirst()
				.flatMap(space -> space.webhooks().find(path.substring(end + 1)));
	}
}
