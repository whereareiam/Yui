package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.authority.AuthorityProvider;
import me.whereareiam.yui.common.authority.pending.ChannelsMessages;
import me.whereareiam.yui.common.authority.pending.GeneratedChannelsMessages;
import me.whereareiam.yui.common.authority.pending.PendingLines;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Announces changes that start waiting in {@code authority.yml}'s {@code confirmations} channel, with a Review button
 * that opens the same review as {@code /yui authority pending}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class ConfirmationsNotice {
	private static final ChannelsMessages.Pending MESSAGES = new GeneratedChannelsMessages().pending();

	private final @NotNull AuthorityProvider authority;
	private final @NotNull Atlas atlas;
	private final @NotNull PendingLines lines;
	private final @NotNull InteractionService interactions;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull HomeGuild home;
	private final @NotNull ObjectProvider<Settings> settings;

	@EventListener
	void onPending(@NotNull PendingQueue.Started started) {
		GuildMessageChannel channel = channel();
		if (channel == null) return;

		DiscordLocale locale = settings.getObject().getLocale();
		String changes = started.getFresh().stream()
				.map(change -> "• " + lines.line(change, locale))
				.collect(Collectors.joining("\n"));
		MessageEmbed notice = embeds.warning()
				.setTitle(texts.resolve(MESSAGES.notice().title(), locale))
				.setDescription(texts.resolve(MESSAGES.notice().description(started.getWaiting()), locale) + "\n\n" + changes)
				.build();
		String label = texts.resolve(MESSAGES.notice().review(), locale);

		channel.sendMessageEmbeds(notice)
				.addComponents(ActionRow.of(interactions.createButton(ButtonStyle.PRIMARY, PendingReview.REVIEW, label)))
				.queue(null, error -> log.warn("[Authority] Could not announce waiting changes in {}: {}", channel.getName(),
						error.getMessage()));
	}

	// The confirmations channel: an Atlas name, such as a channel of channels/, or an id; none before Yui made it.
	private @Nullable GuildMessageChannel channel() {
		ChannelRef confirmations = authority.get().getConfirmations();
		if (confirmations == null) return null;

		return atlas.ids(confirmations).stream()
				.map(id -> home.channel(GuildMessageChannel.class, id))
				.filter(Objects::nonNull)
				.findFirst()
				.orElse(null);
	}
}
