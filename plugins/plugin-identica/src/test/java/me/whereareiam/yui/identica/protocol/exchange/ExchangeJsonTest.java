package me.whereareiam.yui.identica.protocol.exchange;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import me.whereareiam.yui.api.web.WebhookAnswer;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.protocol.BotAction;
import me.whereareiam.yui.identica.protocol.BotRequest;
import me.whereareiam.yui.identica.protocol.ResultStatus;
import me.whereareiam.yui.identica.protocol.model.NetworkMessage;
import me.whereareiam.yui.identica.protocol.model.Result;
import me.whereareiam.yui.identica.protocol.signature.Direction;
import me.whereareiam.yui.identica.protocol.signature.NetworkSignature;
import me.whereareiam.yui.identica.protocol.signature.Stamp;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the samples both sides of the protocol share: that each signature is what Yui makes of it, that Yui takes the
 * requests it should and refuses the others, and that it writes its own messages the same, byte for byte.
 */
class ExchangeJsonTest {
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final String ACCOUNT = IdenticaTestbed.ACCOUNT;
	private static final Map<String, BotRequest> WRITTEN = Map.ofEntries(
			Map.entry("link-redeem", user(BotAction.LINK_REDEEM).with("userName", "Мосс ✿").with("code", "K7QM-4XPA")),
			Map.entry("account-show", user(BotAction.ACCOUNT_SHOW)),
			Map.entry("account-kick", user(BotAction.ACCOUNT_KICK).with("account", ACCOUNT)),
			Map.entry("account-block", user(BotAction.ACCOUNT_BLOCK).with("account", ACCOUNT)),
			Map.entry("account-unblock", user(BotAction.ACCOUNT_UNBLOCK).with("account", ACCOUNT)),
			Map.entry("account-unlink", user(BotAction.ACCOUNT_UNLINK).with("account", ACCOUNT)),
			Map.entry("password-reset", user(BotAction.PASSWORD_RESET).with("account", ACCOUNT)),
			Map.entry("notices-set", user(BotAction.NOTICES_SET).with("account", ACCOUNT).with("on", true)),
			Map.entry("confirmation-set", user(BotAction.CONFIRMATION_SET).with("account", ACCOUNT).with("on", true)),
			Map.entry("login-answer", user(BotAction.LOGIN_ANSWER).with("question", "q-1").with("allow", true)),
			Map.entry("login-undelivered", BotRequest.of(BotAction.LOGIN_UNDELIVERED).with("question", "q-1")),
			Map.entry("links-list", BotRequest.of(BotAction.LINKS_LIST).with("after", "").with("limit", 500))
	);

	@TestFactory
	Stream<DynamicTest> everySignature_IsYuisOwn_WhenTheSampleIsValid() throws IOException {
		byte[] key = IdenticaTestbed.key(samples().path("key").asText());

		return each().stream().map(sample -> DynamicTest.dynamicTest(name(sample), () -> {
			Direction direction = Direction.valueOf(sample.path("direction").asText().toUpperCase());
			Stamp stamp = new Stamp(sample.path("network").asText(), sample.path("time").asLong(), sample.path("nonce").asText());
			String expected = NetworkSignature.sign(key, direction, stamp, body(sample));

			assertEquals(sample.path("valid").asBoolean(), NetworkSignature.matches(expected, sample.path("signature").textValue()));
		}));
	}

	@TestFactory
	Stream<DynamicTest> everyRequest_IsTaken_WhenTheSampleIsValid() throws IOException {
		return each().stream()
				.filter(sample -> sample.path("direction").asText().equals("request"))
				.map(sample -> DynamicTest.dynamicTest(name(sample), () -> {
					try (IdenticaTestbed yui = new IdenticaTestbed()) {
						WebhookAnswer answer = answer(yui, sample);

						assertEquals(sample.path("valid").asBoolean() ? 200 : 401, answer.getStatus());
						if (answer.getStatus() == 401) assertEquals(0, answer.getBody().length);
					}
				}));
	}

	@TestFactory
	Stream<DynamicTest> everyMessage_IsKnownAndComplete() throws IOException {
		return each().stream()
				.filter(sample -> sample.path("direction").asText().equals("request") && sample.path("valid").asBoolean())
				.map(sample -> DynamicTest.dynamicTest(name(sample), () -> {
					for (JsonNode message : JSON.readTree(body(sample)).path("messages")) {
						NetworkMessage read = new ExchangeJson().message(message).orElseThrow();

						assertFalse(read instanceof NetworkMessage.Unknown);
						if (read instanceof Result result) assertTrue(result.getStatus() != ResultStatus.FAILED);
					}
				}));
	}

	@TestFactory
	Stream<DynamicTest> everyMessageOfYui_IsWrittenAsTheSampleHasIt() throws IOException {
		return each().stream()
				.filter(sample -> WRITTEN.containsKey(name(sample)))
				.map(sample -> DynamicTest.dynamicTest(name(sample), () -> {
					ExchangeJson json = new ExchangeJson();
					String message = json.message("b-" + name(sample), WRITTEN.get(name(sample)));

					assertEquals(sample.path("body").asText(), json.answer(List.of(), List.of(message)));
				}));
	}

	private static WebhookAnswer answer(IdenticaTestbed yui, JsonNode sample) {
		Map<String, List<String>> headers = new HashMap<>();
		headers.put("identica-network", List.of(sample.path("network").asText()));
		headers.put("identica-time", List.of(sample.path("time").asText()));
		headers.put("identica-nonce", List.of(sample.path("nonce").asText()));
		if (sample.path("signature").isTextual()) headers.put("identica-signature", List.of(sample.path("signature").asText()));

		var answer = yui.webhook().respond(new WebhookRequest(headers, body(sample))).toCompletableFuture();
		yui.pass(Duration.ofSeconds(25));

		return answer.join();
	}

	private static BotRequest user(BotAction action) {
		return BotRequest.of(action, IdenticaTestbed.MEMBER);
	}

	private static List<JsonNode> each() throws IOException {
		List<JsonNode> all = new ArrayList<>(StreamSupport.stream(samples().path("samples").spliterator(), false).toList());
		assertEquals(29, all.size());

		return all;
	}

	private static JsonNode samples() throws IOException {
		try (InputStream samples = ExchangeJsonTest.class.getResourceAsStream("/samples.json")) {
			return JSON.readTree(samples);
		}
	}

	private static String name(JsonNode sample) {
		return sample.path("name").asText();
	}

	private static byte[] body(JsonNode sample) {
		return sample.path("body").asText().getBytes(StandardCharsets.UTF_8);
	}
}
