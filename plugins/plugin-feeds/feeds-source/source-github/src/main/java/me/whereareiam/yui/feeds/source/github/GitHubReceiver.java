package me.whereareiam.yui.feeds.source.github;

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
import me.whereareiam.yui.feeds.source.github.model.GitHubPayload;
import me.whereareiam.yui.feeds.source.github.model.GitHubSettings;
import me.whereareiam.yui.feeds.source.github.type.GitHubEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Receives the GitHub App's webhooks at {@code /webhooks/<server>/feeds-github}: refuses one whose {@code X-Hub-Signature-256}
 * is not its body's under the App's secret, and hands Feeds the event of every other, a release with the one before it
 * ({@link GitHubReleases}).
 */
@Component
@RequiredArgsConstructor
public class GitHubReceiver implements WebhookReceiver {
	private static final String PREFIX = "sha256=";

	private final @NotNull ObjectProvider<GitHubSettings> settings;
	private final @NotNull GitHubEvents events;
	private final @NotNull FeedPublisher feeds;
	private final @NotNull ReleaseHistory releases;

	@Override
	public void receive(@NotNull WebhookRequest request) {
		String signature = request.header("X-Hub-Signature-256")
				.filter(value -> value.startsWith(PREFIX))
				.map(value -> value.substring(PREFIX.length()))
				.orElse(null);
		if (!WebhookSignature.matches(settings.getObject().getSecret(), request.getBody(), signature))
			throw new WebhookRefusedException(Reason.UNSIGNED, "The signature is not of the webhook's secret");

		Optional<GitHubPayload> payload = FeedJson.read(request.getBody(), GitHubPayload.class);
		if (payload.isEmpty()) throw new WebhookRefusedException(Reason.MALFORMED, "The body is no event GitHub sends");

		GitHubEvent event = GitHubEvent.of(request.header("X-GitHub-Event").orElse(null));
		events.map(event, payload.get())
				.map(mapped -> mapped.toBuilder().details(FeedDetails.of(request.getBody())).build())
				.ifPresent(mapped -> releases.publish(mapped, feeds));
	}
}
