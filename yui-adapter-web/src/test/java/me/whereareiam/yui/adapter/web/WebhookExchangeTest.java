package me.whereareiam.yui.adapter.web;

import com.sun.net.httpserver.HttpServer;
import me.whereareiam.yui.api.exception.WebhookRefusedException;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Answers the requests below {@code /webhooks/} with the receiver of their path.
 */
class WebhookExchangeTest {
	private final List<WebhookRequest> received = new ArrayList<>();
	private final Map<String, WebhookReceiver> receivers = Map.of(
			"feeds-github", received::add,
			"refusing", request -> {
				throw new WebhookRefusedException(WebhookRefusedException.Reason.UNSIGNED, "Not signed");
			},
			"failing", request -> {
				throw new IllegalStateException("Broken");
			});
	private final HttpClient client = HttpClient.newHttpClient();
	private HttpServer server;

	@BeforeEach
	void listen() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext(WebhookExchange.ROOT, new WebhookExchange(path -> Optional.ofNullable(receivers.get(path))));
		server.start();
	}

	@AfterEach
	void stop() {
		server.stop(0);
		client.close();
	}

	@Test
	void aPostToAReceiversPath_IsHandedToIt_AndAccepted() throws Exception {
		HttpResponse<Void> answer = send("POST", "/webhooks/feeds-github/", "{\"zen\": \"Hi\"}");

		assertEquals(202, answer.statusCode());
		assertEquals(1, received.size());
		assertEquals("{\"zen\": \"Hi\"}", new String(received.getFirst().getBody(), StandardCharsets.UTF_8));
		assertEquals(Optional.of("ping"), received.getFirst().header("x-github-event"));
	}

	@Test
	void anotherMethod_OrAnUnknownPath_IsRefusedWithoutAReceiver() throws Exception {
		assertEquals(405, send("PUT", "/webhooks/feeds-github", "{}").statusCode());
		assertEquals(404, send("POST", "/webhooks/feeds-gitlab", "{}").statusCode());
		assertTrue(received.isEmpty());
	}

	@Test
	void aRefusedRequest_IsAnsweredWithItsReason_AndAFailedOneWith500() throws Exception {
		assertEquals(401, send("POST", "/webhooks/refusing", "{}").statusCode());
		assertEquals(500, send("POST", "/webhooks/failing", "{}").statusCode());
	}

	@Test
	void aBodyLargerThanGitHubsLargest_IsRefused() throws Exception {
		assertEquals(413, send("POST", "/webhooks/feeds-github", "x".repeat(WebhookExchange.MOST_BYTES + 1)).statusCode());
		assertTrue(received.isEmpty());
	}

	private HttpResponse<Void> send(String method, String path, String body) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path))
				.method(method, HttpRequest.BodyPublishers.ofString(body))
				.header("X-GitHub-Event", "ping")
				.build();

		return client.send(request, HttpResponse.BodyHandlers.discarding());
	}
}
