package me.whereareiam.yui.identica.connection;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.web.WebhookAnswer;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.api.web.WebhookResponder;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.config.NetworkSettings;
import me.whereareiam.yui.identica.connection.exception.UntrustedRequestException;
import me.whereareiam.yui.identica.connection.network.Networks;
import me.whereareiam.yui.identica.protocol.exchange.ExchangeJson;
import me.whereareiam.yui.identica.protocol.exchange.NetworkRequest;
import me.whereareiam.yui.identica.protocol.exchange.exception.MalformedExchangeException;
import me.whereareiam.yui.identica.protocol.signature.Direction;
import me.whereareiam.yui.identica.protocol.signature.NetworkSignature;
import me.whereareiam.yui.identica.protocol.signature.Stamp;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Where the networks of the server call Yui, {@code /webhooks/<server>/identica}: takes what an instance has to say and
 * answers with what Yui has for it, holding the request until there is something.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class IdenticaWebhook implements WebhookResponder {
	private static final int MOST_BYTES = 256 * 1024;
	private static final int UNTRUSTED = 401;

	private final @NotNull RequestCheck check;
	private final @NotNull ExchangeJson json;
	private final @NotNull Networks networks;
	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull Clock clock;

	@Override
	public int mostBytes() {
		return MOST_BYTES;
	}

	@Override
	public @NotNull CompletionStage<WebhookAnswer> respond(@NotNull WebhookRequest request) {
		Stamp stamp;
		try {
			stamp = check.check(request);
		} catch (UntrustedRequestException untrusted) {
			log.warn("[Identica] Refused a request {}", untrusted.getMessage());
			return CompletableFuture.completedFuture(WebhookAnswer.of(UNTRUSTED));
		}

		NetworkRequest read;
		try {
			read = json.read(request.getBody());
		} catch (MalformedExchangeException malformed) {
			log.warn("[Identica] Could not take a request of {}: {}", stamp.getNetwork(), malformed.getMessage());
			return CompletableFuture.completedFuture(WebhookAnswer.of(malformed.getStatus()));
		}

		return networks.exchange(stamp.getNetwork(), read).thenApply(body -> answer(stamp, body));
	}

	private WebhookAnswer answer(Stamp asked, String body) {
		byte[] key = settings.getObject().network(asked.getNetwork()).map(NetworkSettings::getKey).orElse(new byte[0]);
		// The network was taken out of the settings while its request was held.
		if (key.length == 0) return WebhookAnswer.of(UNTRUSTED);

		Stamp stamp = new Stamp(asked.getNetwork(), clock.millis(), asked.getNonce());

		return WebhookAnswer.builder()
				.header(Headers.NETWORK, stamp.getNetwork())
				.header(Headers.TIME, Long.toString(stamp.getTime()))
				.header(Headers.NONCE, stamp.getNonce())
				.header(Headers.SIGNATURE, NetworkSignature.sign(key, Direction.ANSWER, stamp, body.getBytes(StandardCharsets.UTF_8)))
				.json(body)
				.build();
	}
}
