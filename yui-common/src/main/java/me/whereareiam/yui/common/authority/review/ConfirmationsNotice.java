package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import me.whereareiam.yui.common.authority.pending.ChannelsMessages;
import me.whereareiam.yui.common.authority.pending.GeneratedChannelsMessages;
import me.whereareiam.yui.common.authority.pending.PendingLines;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import me.whereareiam.yui.common.config.provider.ChannelsProvider;
import net.dv8tion.jda.api.JDA;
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

import java.util.stream.Collectors;

/**
 * Announces changes that start waiting in {@code channels.yml}'s {@code confirmations} channel, with a Review button
 * that opens the same review as {@code /yui authority pending}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class ConfirmationsNotice {
	private static final ChannelsMessages.Pending MESSAGES = new GeneratedChannelsMessages().pending();

	private final @NotNull ChannelsProvider channels;
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull PendingLines lines;
	private final @NotNull InteractionService interactions;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull JDA jda;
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

	// The confirmations channel: an id, or the key of a channel of the file Yui made.
	private @Nullable GuildMessageChannel channel() {
		String confirmations = channels.get().getConfirmations();
		if (confirmations == null) return null;

		Long id = confirmations.chars().allMatch(Character::isDigit)
				? Long.valueOf(confirmations)
				: persistence.madeChannels().get(DeclaredKey.channel(confirmations).stored());
		if (id == null) return null;

		return jda.getChannelById(GuildMessageChannel.class, id);
	}
}
