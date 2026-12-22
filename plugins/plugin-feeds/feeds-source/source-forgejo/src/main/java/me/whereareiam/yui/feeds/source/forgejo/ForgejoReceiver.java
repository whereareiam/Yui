package me.whereareiam.yui.feeds.source.forgejo;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.exception.WebhookRefusedException;
import me.whereareiam.yui.api.exception.WebhookRefusedException.Reason;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.feeds.api.FeedPublisher;
import me.whereareiam.yui.feeds.source.FeedDetails;
import me.whereareiam.yui.feeds.source.FeedJson;
import me.whereareiam.yui.feeds.source.ReleaseHistory;
import me.whereareiam.yui.feeds.source.WebhookSignature;
import me.whereareiam.yui.feeds.source.forgejo.model.ForgejoPayload;
import me.whereareiam.yui.feeds.source.forgejo.model.ForgejoSettings;
import me.whereareiam.yui.feeds.source.forgejo.type.ForgejoEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Receives Forgejo's webhooks at {@code /webhooks/<server>/feeds-forgejo}: refuses one whose {@code X-Forgejo-Signature} is not
 * its body's under the secret, and hands Feeds the event of every other, a release with the one before it
 * ({@link ForgejoReleases}).
 */
@Component
@RequiredArgsConstructor
public class ForgejoReceiver implements WebhookReceiver {
	private final @NotNull ObjectProvider<ForgejoSettings> settings;
	private final @NotNull ForgejoEvents events;
	private final @NotNull FeedPublisher feeds;
	private final @NotNull ReleaseHistory releases;

	@Override
	public void receive(@NotNull WebhookRequest request) {
		String signature = request.header("X-Forgejo-Signature").orElse(null);
		if (!WebhookSignature.matches(settings.getObject().getSecret(), request.getBody(), signature))
			throw new WebhookRefusedException(Reason.UNSIGNED, "The signature is not of the webhook's secret");

		Optional<ForgejoPayload> payload = FeedJson.read(request.getBody(), ForgejoPayload.class);
		if (payload.isEmpty()) throw new WebhookRefusedException(Reason.MALFORMED, "The body is no event Forgejo sends");

		ForgejoEvent event = ForgejoEvent.of(request.header("X-Forgejo-Event").orElse(null));
		events.map(event, payload.get())
				.map(mapped -> mapped.toBuilder().details(FeedDetails.of(request.getBody())).build())
				.ifPresent(mapped -> releases.publish(mapped, feeds));
	}
}
