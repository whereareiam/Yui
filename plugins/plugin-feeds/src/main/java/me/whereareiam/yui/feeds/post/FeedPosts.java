package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.route.Route;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sends a route's posts to its channel: an event's as the route's look renders it, by {@link EventView} or
 * {@link AnnouncementView}, and the route's mention under it. A post pings the route's role and nobody else, whatever
 * the text it shows says. A channel Yui cannot find or write to is logged, and the post is lost.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeedPosts {
	private final @NotNull JDA jda;
	private final @NotNull EventView view;
	private final @NotNull AnnouncementView announcements;

	/**
	 * @param route the route that posts it
	 * @param event the event to post in its channel
	 */
	public void post(@NotNull Route route, @NotNull FeedEvent event) {
		send(route, switch (route.getSettings().getLook()) {
			case EMBED -> new MessageCreateBuilder().setEmbeds(view.render(event));
			case ANNOUNCEMENT -> announcements.render(event);
		});
	}

	/**
	 * @param route  the route that posts them
	 * @param embeds the post's embeds, at most ten
	 */
	public void send(@NotNull Route route, @NotNull List<MessageEmbed> embeds) {
		send(route, new MessageCreateBuilder().setEmbeds(embeds));
	}

	private void send(Route route, MessageCreateBuilder message) {
		GuildMessageChannel target = jda.getChannelById(GuildMessageChannel.class, route.getChannel());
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

		target.sendMessage(message.build())
				.queue(null, failure -> log.error("[Feeds] Could not post to channel {}", route.getChannel(), failure));
	}
}
