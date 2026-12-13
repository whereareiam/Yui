package me.whereareiam.yui.common.web;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.common.plugin.OwnBeans;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A plugin's own {@link WebhookReceiver}s, served below {@code /webhooks/<plugin id>} while it runs.
 */
@Component
@Order(13)
@RequiredArgsConstructor
class WebhookReceiversPart implements PluginPart {
	private final @NotNull DefaultWebhookReceivers receivers;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Deque<Runnable> added = new ArrayDeque<>();
		try {
			OwnBeans.of(plugin, WebhookReceiver.class).forEach(receiver -> added.push(receivers.add(id, receiver)));
		} catch (IllegalArgumentException | IllegalStateException refused) {
			removeAll(added);
			throw refused;
		}

		return () -> removeAll(added);
	}

	private static void removeAll(Deque<Runnable> added) {
		while (!added.isEmpty()) added.pop().run();
	}
}
