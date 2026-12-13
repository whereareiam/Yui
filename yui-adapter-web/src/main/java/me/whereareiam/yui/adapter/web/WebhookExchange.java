package me.whereareiam.yui.adapter.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.exception.WebhookRefusedException;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookReceivers;
import me.whereareiam.yui.api.web.WebhookRequest;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

/**
 * Answers one request below {@code /webhooks/}: a {@code POST} to the path of a running plugin's receiver is handed to
 * it, with its body of at most {@link #MOST_BYTES}, and answered with {@code 202} once it returns. Any other method, an
 * unknown path or a larger body is refused without a receiver. A request the receiver refuses is answered with its
 * reason's status, and one it fails on with {@code 500} and logged, so its service may send again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookExchange implements HttpHandler {
	/**
	 * Where webhooks are received.
	 */
	static final String ROOT = "/webhooks/";

	/**
	 * The largest body a receiver is handed, GitHub's largest payload.
	 */
	static final int MOST_BYTES = 25 * 1024 * 1024;

	private final @NotNull WebhookReceivers receivers;

	@Override
	public void handle(@NotNull HttpExchange exchange) throws IOException {
		try (exchange) {
			exchange.sendResponseHeaders(answer(exchange), -1);
		}
	}

	private int answer(HttpExchange exchange) throws IOException {
		if (RequestMethod.of(exchange.getRequestMethod()) != RequestMethod.POST) return 405;

		Optional<WebhookReceiver> receiver = receivers.find(path(exchange));
		if (receiver.isEmpty()) return 404;

		byte[] body = read(exchange.getRequestBody());
		if (body.length > MOST_BYTES) return 413;

		return receive(receiver.get(), new WebhookRequest(exchange.getRequestHeaders(), body));
	}

	private static String path(HttpExchange exchange) {
		String path = exchange.getRequestURI().getPath().substring(ROOT.length());

		return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
	}

	private static byte[] read(InputStream body) throws IOException {
		try (body) {
			return body.readNBytes(MOST_BYTES + 1);
		}
	}

	private static int receive(WebhookReceiver receiver, WebhookRequest request) {
		try {
			receiver.receive(request);
			return 202;
		} catch (WebhookRefusedException refused) {
			log.debug("[Web] The webhook receiver {} refused a request: {}", receiver.getClass().getName(), refused.getMessage());
			return refused.getReason().getStatus();
		} catch (RuntimeException failure) {
			log.error("[Web] The webhook receiver {} failed", receiver.getClass().getName(), failure);
			return 500;
		}
	}
}
