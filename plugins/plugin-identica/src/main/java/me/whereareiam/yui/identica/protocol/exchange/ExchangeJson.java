package me.whereareiam.yui.identica.protocol.exchange;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.exchange.exception.MalformedExchangeException;
import me.whereareiam.yui.identica.protocol.model.NetworkMessage;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Reads what instances send and writes what Yui answers, in version 1 of the protocol. Fields it does not know are
 * passed over.
 */
@Component
public class ExchangeJson {
	/**
	 * The most messages one body carries.
	 */
	public static final int MOST_MESSAGES = 50;
	private static final int VERSION = 1;
	private static final int LONGEST_WAIT = 25;
	private static final int LONGEST_NAME = 64;

	private final ObjectMapper json = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

	/**
	 * @param body a body whose signature was checked
	 * @return what it says
	 * @throws MalformedExchangeException when it is not readable, or of another version
	 */
	public @NotNull NetworkRequest read(byte @NotNull [] body) {
		JsonNode root = tree(body);
		int version = root.path("version").asInt();
		if (version != VERSION) throw MalformedExchangeException.version(version);

		List<JsonNode> messages = new ArrayList<>();
		root.path("messages").forEach(messages::add);
		if (messages.size() > MOST_MESSAGES)
			throw MalformedExchangeException.because("It carries more than " + MOST_MESSAGES + " messages");

		List<String> received = new ArrayList<>();
		root.path("received").forEach(id -> received.add(id.asText()));

		return NetworkRequest.builder()
				.networkName(name(root, "networkName"))
				.instance(name(root, "instance"))
				.run(name(root, "run"))
				.patience(Duration.ofSeconds(Math.clamp(root.path("wait").asInt(), 0, LONGEST_WAIT)))
				.received(received)
				.messages(messages)
				.build();
	}

	/**
	 * @param message one message of a request
	 * @return it, or empty when it lacks what its type needs
	 */
	public @NotNull Optional<NetworkMessage> message(@NotNull JsonNode message) {
		try {
			return Optional.of(json.treeToValue(message, NetworkMessage.class));
		} catch (JsonProcessingException | IllegalArgumentException unreadable) {
			return Optional.empty();
		}
	}

	/**
	 * @param id      the message's id
	 * @param request what Yui asks
	 * @return the message
	 */
	public @NotNull String message(@NotNull String id, @NotNull BotRequest request) {
		ObjectNode message = json.createObjectNode().put("id", id).put("type", request.getAction().getWire());
		request.getFields().forEach(message::set);

		return message.toString();
	}

	/**
	 * @param received the ids of the messages Yui took
	 * @param messages Yui's own messages, as {@link #message(String, BotRequest)} writes them
	 * @return the answer's body
	 */
	public @NotNull String answer(@NotNull Collection<String> received, @NotNull Collection<String> messages) {
		String taken = json.valueToTree(received).toString();

		return "{\"version\":" + VERSION + ",\"received\":" + taken + ",\"messages\":[" + String.join(",", messages) + "]}";
	}

	private JsonNode tree(byte[] body) {
		try {
			JsonNode root = json.readTree(body);
			if (root.isObject()) return root;
		} catch (IOException unreadable) {
			// The parser's own words repeat the body, which may hold an address.
			throw MalformedExchangeException.because("It is not JSON");
		}

		throw MalformedExchangeException.because("It is no JSON object");
	}

	private static String name(JsonNode root, String field) {
		String name = root.path(field).asText();
		if (name.isBlank() || name.length() > LONGEST_NAME)
			throw MalformedExchangeException.because("Its " + field + " is missing or too long");

		return name;
	}
}
