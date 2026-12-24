package me.whereareiam.yui.adapter.web;

import com.sun.net.httpserver.HttpServer;
import me.whereareiam.yui.api.exception.WebhookRefusedException;
import me.whereareiam.yui.api.web.WebhookAnswer;
import me.whereareiam.yui.api.web.WebhookHandler;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.api.web.WebhookResponder;
import me.whereareiam.yui.common.scheduler.DefaultScheduler;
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
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Answers the requests below {@code /webhooks/} with the receiver of their path.
 */
class WebhookExchangeTest {
	private final List<WebhookRequest> received = new ArrayList<>();
	private final List<CompletableFuture<WebhookAnswer>> held = new CopyOnWriteArrayList<>();
	private final Semaphore arrived = new Semaphore(0);
	private final Map<String, WebhookHandler> handlers = Map.of(
			"feeds-github", (WebhookReceiver) received::add,
			"refusing", (WebhookReceiver) request -> {
				throw new WebhookRefusedException(WebhookRefusedException.Reason.UNSIGNED, "Not signed");
			},
			"failing", (WebhookReceiver) request -> {
				throw new IllegalStateException("Broken");
			},
			"echo", new Echo(),
			"holding", (WebhookResponder) request -> hold());
	private final DefaultScheduler scheduler = DefaultScheduler.start(Clock.systemUTC());
	private final HttpClient client = HttpClient.newHttpClient();
	private HttpServer server;

	@BeforeEach
	void listen() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext(WebhookExchange.ROOT, new WebhookExchange(path -> Optional.ofNullable(handlers.get(path)), scheduler));
		server.start();
	}

	@AfterEach
	void stop() {
		server.stop(0);
		scheduler.close();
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

	@Test
	void aResponder_AnswersWithItsStatusHeadersAndBody() throws Exception {
		HttpResponse<String> answer = client.send(request("POST", "/webhooks/echo", "hello"), HttpResponse.BodyHandlers.ofString());

		assertEquals(201, answer.statusCode());
		assertEquals("hello", answer.body());
		assertEquals(Optional.of("ping"), answer.headers().firstValue("X-Echo"));
	}

	@Test
	void aBodyLargerThanAResponderTakes_IsRefused() throws Exception {
		assertEquals(413, send("POST", "/webhooks/echo", "x".repeat(Echo.MOST + 1)).statusCode());
	}

	@Test
	void aRefusalOrAFailureThatComesLater_IsAnsweredLikeOneAtOnce() throws Exception {
		CompletableFuture<HttpResponse<Void>> refused = sendLater("/webhooks/holding");
		await(1);
		held.getFirst().completeExceptionally(new WebhookRefusedException(WebhookRefusedException.Reason.MALFORMED, "Unreadable"));
		assertEquals(400, refused.get(5, TimeUnit.SECONDS).statusCode());

		CompletableFuture<HttpResponse<Void>> failed = sendLater("/webhooks/holding");
		await(1);
		held.getLast().completeExceptionally(new IllegalStateException("Broken"));
		assertEquals(500, failed.get(5, TimeUnit.SECONDS).statusCode());
	}

	// The server of this test has one thread for all its requests, so a held request that kept it would stop the rest.
	@Test
	void heldRequests_KeepNoThread_AndAreAnsweredOnceTheyAreReleased() throws Exception {
		List<CompletableFuture<HttpResponse<Void>>> waiting = IntStream.range(0, 30)
				.mapToObj(ignored -> sendLater("/webhooks/holding"))
				.toList();
		await(30);

		assertEquals(202, send("POST", "/webhooks/feeds-github", "{}").statusCode());
		assertTrue(waiting.stream().noneMatch(CompletableFuture::isDone));

		held.forEach(answer -> answer.complete(WebhookAnswer.of(204)));
		for (CompletableFuture<HttpResponse<Void>> answer : waiting) assertEquals(204, answer.get(5, TimeUnit.SECONDS).statusCode());
	}

	private CompletableFuture<WebhookAnswer> hold() {
		CompletableFuture<WebhookAnswer> answer = new CompletableFuture<>();
		held.add(answer);
		arrived.release();

		return answer;
	}

	private void await(int requests) throws InterruptedException {
		assertTrue(arrived.tryAcquire(requests, 10, TimeUnit.SECONDS));
	}

	private CompletableFuture<HttpResponse<Void>> sendLater(String path) {
		return client.sendAsync(request("POST", path, "{}"), HttpResponse.BodyHandlers.discarding());
	}

	private HttpResponse<Void> send(String method, String path, String body) throws IOException, InterruptedException {
		return client.send(request(method, path, body), HttpResponse.BodyHandlers.discarding());
	}

	private HttpRequest request(String method, String path, String body) {
		return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path))
				.method(method, HttpRequest.BodyPublishers.ofString(body))
				.header("X-GitHub-Event", "ping")
				.build();
	}

	/**
	 * Answers with what it was sent.
	 */
	private static final class Echo implements WebhookResponder {
		private static final int MOST = 16;

		@Override
		public int mostBytes() {
			return MOST;
		}

		@Override
		public CompletionStage<WebhookAnswer> respond(WebhookRequest request) {
			return CompletableFuture.completedFuture(WebhookAnswer.builder()
					.status(201)
					.header("X-Echo", request.header("X-GitHub-Event").orElse(""))
					.body(request.getBody())
					.build());
		}
	}
}
