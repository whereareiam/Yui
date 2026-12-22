package me.whereareiam.yui.adapter.web;

import com.sun.net.httpserver.HttpServer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.installation.api.Installation;
import me.whereareiam.yui.installation.api.model.config.WebSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Listens on {@code settings.yml}'s {@code web.port} for the webhooks of outside services and hands each request below
 * {@code /webhooks/} to {@link WebhookExchange}. Without a port it does not start. The port and address are read once,
 * as Yui starts; a reload does not move them.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebServer implements LifecycleTask {
	private final @NotNull Installation installation;
	private final @NotNull Scheduler scheduler;
	private final @NotNull WebhookExchange exchange;

	private @Nullable HttpServer server;

	@Override
	public @NotNull String getName() {
		return "WEB";
	}

	// A webhook goes to a plugin of a server, so the servers are there first.
	@Override
	public @NotNull List<String> getDependencies() {
		return List.of("SERVERS");
	}

	@Override
	public boolean shouldRun() {
		return installation.settings().getWeb().getPort() != null;
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		WebSettings web = installation.settings().getWeb();
		InetSocketAddress address = new InetSocketAddress(web.getAddress(), Objects.requireNonNull(web.getPort()));

		try {
			server = HttpServer.create(address, 0);
		} catch (IOException exception) {
			throw new UncheckedIOException("Yui cannot listen on " + address, exception);
		}

		server.createContext(WebhookExchange.ROOT, exchange);
		server.setExecutor(work -> scheduler.run("web request", work));
		server.start();
		log.info("[Web] Listening on {} for webhooks", address);

		return CompletableFuture.completedFuture(null);
	}

	@Override
	public @NotNull CompletableFuture<Void> stop() {
		if (server != null) server.stop(1);
		server = null;

		return CompletableFuture.completedFuture(null);
	}
}
