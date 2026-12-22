package me.whereareiam.yui;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.web.WebhookReceivers;
import me.whereareiam.yui.common.fluctlight.SharedLanguages;
import me.whereareiam.yui.installation.api.Reloads;
import me.whereareiam.yui.installation.api.model.Server;
import me.whereareiam.yui.installation.server.ServerSpace;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * A server's space as the running context of {@link ServerApplication}.
 */
@RequiredArgsConstructor
final class ServerContext implements ServerSpace {
	private final @NotNull Server server;
	@Getter(AccessLevel.PACKAGE)
	private final @NotNull ConfigurableApplicationContext context;

	@Override
	public @NotNull Server server() {
		return server;
	}

	@Override
	public @NotNull WebhookReceivers webhooks() {
		return context.getBean(WebhookReceivers.class);
	}

	@Override
	public void reload() {
		context.getBean(Reloads.class).all();
	}

	@Override
	public void languagesChanged(long person) {
		context.getBean(SharedLanguages.class).changedElsewhere(person);
	}

	@Override
	public void close() {
		context.close();
	}
}
