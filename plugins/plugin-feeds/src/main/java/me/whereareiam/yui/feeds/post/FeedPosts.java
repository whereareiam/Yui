package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.route.Route;
import me.whereareiam.yui.feeds.type.Speaker;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.attribute.IWebhookContainer;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Sends a route's posts to its channel: an event's as the route's look renders it, by {@link EventEmbeds} or
 * {@link AnnouncementView}, and the route's mention under it. A post pings the route's role and nobody else, whatever
 * the text it shows says. A route that posts as the service does so through Yui's webhook in the channel, by
 * {@link ChannelWebhooks}. A channel Yui cannot find or write to, or whose webhooks it may not manage when it needs
 * to, is logged, and the post is lost.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeedPosts {
	private final @NotNull HomeGuild home;
	private final @NotNull EventEmbeds embeds;
	private final @NotNull AnnouncementView announcements;
	private final @NotNull ChannelWebhooks webhooks;

	/**
	 * @param route the route that posts it
	 * @param event the event to post in its channel
	 */
	public void post(@NotNull Route route, @NotNull FeedEvent event) {
		Optional<MessageCreateBuilder> message = switch (route.getSettings().getLook()) {
			case EMBED -> embeds.render(route.getSettings(), event).map(embed -> new MessageCreateBuilder().setEmbeds(embed));
			case ANNOUNCEMENT -> Optional.of(announcements.render(event));
		};

		message.ifPresent(post -> send(route, post, route.getSettings().getSpeaker() == Speaker.SERVICE ? event.getSource() : null));
	}

	/**
	 * Posts embeds as Yui, such as a digest's.
	 *
	 * @param route  the route that posts them
	 * @param embeds the post's embeds, at most ten
	 */
	public void send(@NotNull Route route, @NotNull List<MessageEmbed> embeds) {
		send(route, new MessageCreateBuilder().setEmbeds(embeds), null);
	}

	private void send(Route route, MessageCreateBuilder message, @Nullable FeedSource service) {
		GuildMessageChannel target = home.channel(GuildMessageChannel.class, route.getChannel());
		if (target == null) {
			log.warn("[Feeds] Channel {} is not found, or Yui cannot write in it; a post is lost", route.getChannel());
			return;
		}

		message.setAllowedMentions(List.of());
		Long mention = route.getMention();
		if (mention != null) {
			message.addContent((message.getContent().isEmpty() ? "" : "\n\n") + "<@&" + mention + ">");
			message.mentionRoles(mention);
		}

		if (service == null) {
			target.sendMessage(message.build())
					.queue(null, failure -> log.error("[Feeds] Could not post to channel {}", route.getChannel(), failure));
			return;
		}

		if (!(target instanceof IWebhookContainer container)) {
			log.warn("[Feeds] Channel {} has no webhooks, so the route {} cannot post as {} in it; a post is lost",
					target.getName(), route.getName(), service.getName());
			return;
		}
		if (!container.getGuild().getSelfMember().hasPermission(container, Permission.MANAGE_WEBHOOKS)) {
			log.warn("[Feeds] Yui may not manage the webhooks of channel {}, which the route {} needs to post as {}; a post "
					+ "is lost", target.getName(), route.getName(), service.getName());
			return;
		}

		post(container, message.build(), service, true);
	}

	// Someone may have deleted Yui's webhook since it was found: then Yui forgets it and posts once more, through a new one.
	private void post(IWebhookContainer channel, MessageCreateData message, FeedSource service, boolean again) {
		webhooks.of(channel)
				.thenCompose(webhook -> webhook.sendMessage(message)
						.setUsername(service.getName())
						.setAvatarUrl(service.getIcon())
						.submit())
				.whenComplete((sent, failure) -> {
					if (failure == null) return;

					Throwable cause = failure.getCause() == null ? failure : failure.getCause();
					if (again && cause instanceof ErrorResponseException error
							&& error.getErrorResponse() == ErrorResponse.UNKNOWN_WEBHOOK) {
						webhooks.forget(channel.getIdLong());
						post(channel, message, service, false);
						return;
					}

					log.error("[Feeds] Could not post as {} to channel {}", service.getName(), channel.getName(), cause);
				});
	}
}
