package me.whereareiam.yui.adapter.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.exception.WebhookRefusedException;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.web.WebhookAnswer;
import me.whereareiam.yui.api.web.WebhookHandler;
import me.whereareiam.yui.api.web.WebhookHandlers;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.api.web.WebhookResponder;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Answers one request below {@code /webhooks/}: a {@code POST} to the path of a running plugin's handler is handed to
 * it, with its body. A {@link WebhookReceiver} takes at most {@link #MOST_BYTES} and is answered for with {@code 202}
 * once it returns; a {@link WebhookResponder} answers itself, and its request waits for that without a thread. Any other
 * method, an unknown path or a larger body is refused without a handler. A request the handler refuses is answered with
 * its reason's status, and one it fails on with {@code 500} and logged, so its service may send again.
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

	private final @NotNull WebhookHandlers handlers;
	private final @NotNull Scheduler scheduler;

	@Override
	public void handle(@NotNull HttpExchange exchange) throws IOException {
		CompletableFuture<WebhookAnswer> answer;
		try {
			answer = answer(exchange);
		} catch (IOException gone) {
			exchange.close();
			throw gone;
		}

		if (answer.isDone()) send(exchange, answer.join());
		else answer.thenAccept(late -> scheduler.run("web answer", () -> send(exchange, late)));
	}

	private CompletableFuture<WebhookAnswer> answer(HttpExchange exchange) throws IOException {
		if (RequestMethod.of(exchange.getRequestMethod()) != RequestMethod.POST) return status(405);

		Optional<WebhookHandler> handler = handlers.find(path(exchange));
		if (handler.isEmpty()) return status(404);

		int most = mostBytes(handler.get());
		byte[] body = read(exchange.getRequestBody(), most);
		if (body.length > most) return status(413);

		return ask(handler.get(), new WebhookRequest(exchange.getRequestHeaders(), body));
	}

	private static CompletableFuture<WebhookAnswer> status(int status) {
		return CompletableFuture.completedFuture(WebhookAnswer.of(status));
	}

	private static String path(HttpExchange exchange) {
		String path = exchange.getRequestURI().getPath().substring(ROOT.length());

		return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
	}

	private static int mostBytes(WebhookHandler handler) {
		return switch (handler) {
			case WebhookReceiver ignored -> MOST_BYTES;
			case WebhookResponder responder -> responder.mostBytes();
		};
	}

	private static byte[] read(InputStream body, int most) throws IOException {
		try (body) {
			return body.readNBytes(most + 1);
		}
	}

	private static CompletableFuture<WebhookAnswer> ask(WebhookHandler handler, WebhookRequest request) {
		try {
			return switch (handler) {
				case WebhookReceiver receiver -> {
					receiver.receive(request);
					yield status(202);
				}
				case WebhookResponder responder -> responder.respond(request).toCompletableFuture().copy()
						.orTimeout(WebhookResponder.LONGEST_WAIT.toMillis(), TimeUnit.MILLISECONDS)
						.exceptionally(failure -> failed(handler, failure instanceof CompletionException ? failure.getCause() : failure));
			};
		} catch (RuntimeException failure) {
			return CompletableFuture.completedFuture(failed(handler, failure));
		}
	}

	private static WebhookAnswer failed(WebhookHandler handler, Throwable failure) {
		return switch (failure) {
			case WebhookRefusedException refused -> {
				log.debug("[Web] The webhook handler {} refused a request: {}", handler.getClass().getName(), refused.getMessage());
				yield WebhookAnswer.of(refused.getReason().getStatus());
			}
			case TimeoutException late -> {
				log.warn("[Web] The webhook handler {} held a request for {} without an answer", handler.getClass().getName(),
						WebhookResponder.LONGEST_WAIT);
				yield WebhookAnswer.of(503);
			}
			default -> {
				log.error("[Web] The webhook handler {} failed", handler.getClass().getName(), failure);
				yield WebhookAnswer.of(500);
			}
		};
	}

	// The service may have gone while its request waited, which only shows here.
	private static void send(HttpExchange exchange, WebhookAnswer answer) {
		try (exchange) {
			answer.getHeaders().forEach(exchange.getResponseHeaders()::set);

			byte[] body = answer.getBody();
			exchange.sendResponseHeaders(answer.getStatus(), body.length == 0 ? -1 : body.length);
			if (body.length == 0) return;

			try (OutputStream response = exchange.getResponseBody()) {
				response.write(body);
			}
		} catch (IOException gone) {
			log.debug("[Web] A request was gone before its answer: {}", gone.getMessage());
		}
	}
}
