package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sends posts to channels, an event's as {@link EventView} renders it. A channel Yui cannot find or write to is
 * logged, and the post is lost.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeedPosts {
	private final @NotNull JDA jda;
	private final @NotNull EventView view;

	/**
	 * @param channel the channel's id
	 * @param event   the event to post there
	 */
	public void post(long channel, @NotNull FeedEvent event) {
		send(channel, List.of(view.render(event)));
	}

	/**
	 * @param channel the channel's id
	 * @param embeds  the post's embeds, at most ten
	 */
	public void send(long channel, @NotNull List<MessageEmbed> embeds) {
		GuildMessageChannel target = jda.getChannelById(GuildMessageChannel.class, channel);
		if (target == null) {
			log.warn("[Feeds] Channel {} is not found, or Yui cannot write in it; a post is lost", channel);
			return;
		}

		target.sendMessageEmbeds(embeds).queue(null, failure -> log.error("[Feeds] Could not post to channel {}", channel, failure));
	}
}
