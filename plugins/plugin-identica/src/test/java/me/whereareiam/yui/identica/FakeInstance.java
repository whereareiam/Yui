package me.whereareiam.yui.identica;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import me.whereareiam.yui.api.web.WebhookAnswer;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.api.web.WebhookResponder;
import me.whereareiam.yui.identica.protocol.signature.Direction;
import me.whereareiam.yui.identica.protocol.signature.NetworkSignature;
import me.whereareiam.yui.identica.protocol.signature.Stamp;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * An instance of a network as Identica's side is written down: signs each request, checks each answer, keeps one
 * request open while it is started, and answers what it is asked as the test says.
 */
public final class FakeInstance {
	private static final ObjectMapper JSON = new ObjectMapper();

	private final WebhookResponder bot;
	private final Clock clock;
	private final String network;
	private final byte[] key;
	private final String name;
	private final String run = UUID.randomUUID().toString();
	private final List<JsonNode> heard = new ArrayList<>();
	private final List<String> took = new ArrayList<>();
	private String networkName = "Lantern Network";
	private Function<JsonNode, String> answers = message -> null;
	private CompletableFuture<WebhookAnswer> held;
	private boolean stopped;

	public FakeInstance(WebhookResponder bot, Clock clock, String network, byte[] key, String name) {
		this.bot = bot;
		this.clock = clock;
		this.network = network;
		this.key = key.clone();
		this.name = name;
	}

	/**
	 * @param answers what it answers a message, the fields of a result as JSON; null to stay silent
	 * @return this instance
	 */
	public FakeInstance answering(Function<JsonNode, String> answers) {
		this.answers = answers;

		return this;
	}

	/**
	 * @param networkName what the network calls itself from now on
	 * @return this instance
	 */
	public FakeInstance calling(String networkName) {
		this.networkName = networkName;

		return this;
	}

	/**
	 * Opens the request the bot holds, and a new one after each answer.
	 */
	public FakeInstance start() {
		List<String> received = List.copyOf(took);
		took.clear();
		held = send(body(25, received, List.of()));
		held.thenAccept(answer -> {
			if (stopped || answer.getStatus() != 200) return;

			List<JsonNode> messages = new ArrayList<>();
			read(answer).path("messages").forEach(messages::add);
			messages.forEach(message -> took.add(message.path("id").asText()));
			// The bot lets go of a request that was held long enough; the test decides when to wait again.
			if (messages.isEmpty()) return;

			heard.addAll(messages);
			start();
			messages.forEach(this::answer);
		});

		return this;
	}

	/**
	 * Goes away without a word; the request it holds stays open at the bot.
	 */
	public void stop() {
		stopped = true;
	}

	/**
	 * @param message a message as JSON, without an id
	 * @return the message's id
	 */
	public String tell(String message) {
		String id = UUID.randomUUID().toString();
		tell(id, message);

		return id;
	}

	/**
	 * @return the ids the bot says it took
	 */
	public List<String> tell(String id, String message) {
		ObjectNode node = (ObjectNode) parse(message);
		node.put("id", id);
		List<String> received = new ArrayList<>();
		read(send(body(0, List.of(), List.of(node))).join()).path("received").forEach(taken -> received.add(taken.asText()));

		return received;
	}

	/**
	 * @return the types of what it was asked, in order
	 */
	public List<String> asked() {
		return heard.stream().map(message -> message.path("type").asText()).toList();
	}

	public JsonNode last() {
		return heard.getLast();
	}

	public boolean isHeld() {
		return held != null && !held.isDone();
	}

	public CompletableFuture<WebhookAnswer> send(String body) {
		Stamp stamp = new Stamp(network, clock.millis(), UUID.randomUUID().toString());
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

		return bot.respond(new WebhookRequest(Map.of(
				"Identica-Network", List.of(network),
				"Identica-Time", List.of(Long.toString(stamp.getTime())),
				"Identica-Nonce", List.of(stamp.getNonce()),
				"Identica-Signature", List.of(NetworkSignature.sign(key, Direction.REQUEST, stamp, bytes))
		), bytes)).toCompletableFuture();
	}

	public String body(int wait, List<String> received, List<JsonNode> messages) {
		ObjectNode body = JSON.createObjectNode()
				.put("version", 1)
				.put("networkName", networkName)
				.put("instance", name)
				.put("run", run)
				.put("wait", wait);
		ArrayNode ids = body.putArray("received");
		received.forEach(ids::add);
		body.putArray("messages").addAll(messages);

		return body.toString();
	}

	private void answer(JsonNode message) {
		String fields = answers.apply(message);
		if (fields == null) return;

		ObjectNode result = (ObjectNode) parse(fields);
		tell(result.put("type", "result").put("request", message.path("id").asText()).toString());
	}

	private JsonNode read(WebhookAnswer answer) {
		Map<String, String> headers = answer.getHeaders();
		Stamp stamp = new Stamp(network, Long.parseLong(headers.get("Identica-Time")), headers.get("Identica-Nonce"));
		String expected = NetworkSignature.sign(key, Direction.ANSWER, stamp, answer.getBody());
		if (!expected.equals(headers.get("Identica-Signature"))) throw new AssertionError("The bot signed its answer wrongly");

		return parse(new String(answer.getBody(), StandardCharsets.UTF_8));
	}

	private static JsonNode parse(String json) {
		try {
			return JSON.readTree(json);
		} catch (IOException malformed) {
			throw new UncheckedIOException(malformed);
		}
	}
}
