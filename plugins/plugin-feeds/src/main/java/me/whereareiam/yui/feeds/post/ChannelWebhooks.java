package me.whereareiam.yui.feeds.post;

import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.Webhook;
import net.dv8tion.jda.api.entities.channel.attribute.IWebhookContainer;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The webhook Yui posts through in each channel when a route posts as the service: Yui's own by the name
 * {@value #NAME}, found among the channel's or made the first time, and kept until someone deletes it.
 */
@Component
public class ChannelWebhooks {
	/**
	 * The name of Yui's webhook, which Discord shows in the channel's settings.
	 */
	static final String NAME = "Feeds";

	private final Map<Long, CompletableFuture<Webhook>> webhooks = new ConcurrentHashMap<>();

	/**
	 * @param channel a channel Yui may manage the webhooks of
	 * @return Yui's webhook in it; when finding or making it fails, the next call tries again
	 */
	public @NotNull CompletableFuture<Webhook> of(@NotNull IWebhookContainer channel) {
		long id = channel.getIdLong();
		CompletableFuture<Webhook> webhook = webhooks.computeIfAbsent(id, key -> find(channel));
		webhook.whenComplete((found, failure) -> {
			if (failure != null) webhooks.remove(id, webhook);
		});

		return webhook;
	}

	/**
	 * Forgets the webhook of a channel, after Discord said it is gone, so that the next post finds or makes another.
	 *
	 * @param channel the channel, by id
	 */
	public void forget(long channel) {
		webhooks.remove(channel);
	}

	private static CompletableFuture<Webhook> find(IWebhookContainer channel) {
		User self = channel.getJDA().getSelfUser();

		return channel.retrieveWebhooks().submit().thenCompose(existing -> existing.stream()
				.filter(webhook -> NAME.equals(webhook.getName()) && self.equals(webhook.getOwnerAsUser()))
				.findFirst()
				.map(CompletableFuture::completedFuture)
				.orElseGet(() -> channel.createWebhook(NAME).reason("Feeds posts as the services its events come from").submit()));
	}
}
