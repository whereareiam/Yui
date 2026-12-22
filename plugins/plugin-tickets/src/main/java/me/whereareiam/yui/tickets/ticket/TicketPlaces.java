package me.whereareiam.yui.tickets.ticket;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.tickets.model.TicketSettings;
import me.whereareiam.yui.tickets.model.Topic;
import me.whereareiam.yui.tickets.model.Topics;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Where a ticket's thread opens: under the topic's {@code thread} channel; without one, under the text channel the ticket
 * was asked for in, or that channel's own channel for a thread; anywhere else, such as a direct message, a voice channel
 * or a forum, under {@code settings.yml}'s {@code parent}, and without one under {@code conversations.yml}'s
 * {@code defaults.thread.parent}.
 */
@Component
@RequiredArgsConstructor
public class TicketPlaces {
	private final @NotNull HomeGuild home;
	private final @NotNull ObjectProvider<Topics> topics;
	private final @NotNull ObjectProvider<TicketSettings> settings;

	/**
	 * @param topic   the topic's id
	 * @param askedIn the channel the ticket was asked for in, by id, or {@code null} in a direct message
	 * @return the channel the thread opens under, or {@code null} for {@code conversations.yml}'s default
	 */
	public @Nullable ChannelRef parent(@NotNull String topic, @Nullable Long askedIn) {
		Topic found = topics.getObject().get(topic).orElse(null);
		if (found != null && found.getThread() != null) return found.getThread();

		TextChannel here = askedIn == null ? null : text(home.channel(GuildChannel.class, askedIn));
		if (here != null) return ChannelRef.of(here.getId());

		return settings.getObject().getParent();
	}

	private static @Nullable TextChannel text(@Nullable GuildChannel channel) {
		if (channel instanceof TextChannel text) return text;
		if (channel instanceof ThreadChannel thread && thread.getParentChannel() instanceof TextChannel text) return text;

		return null;
	}
}
