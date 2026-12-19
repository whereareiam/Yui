package me.whereareiam.yui.common.panel.embed;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * What {@code /embed} does once confirmed: posts the embed in its channel, or edits Yui's message with it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmbedPosting {
	private static final EmbedMessages.Confirm MESSAGES = new GeneratedEmbedMessages().confirm();
	private static final EmbedMessages.Problem PROBLEMS = new GeneratedEmbedMessages().problem();

	private final @NotNull HomeGuild home;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@NotNull String label(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		if (draft.editing()) return texts.resolve(MESSAGES.save(), user);

		GuildMessageChannel channel = channel(draft);

		return texts.resolve(MESSAGES.post(channel == null ? String.valueOf(draft.getChannel()) : channel.getName()), user);
	}

	@NotNull CompletableFuture<String> confirm(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		GuildMessageChannel channel = channel(draft);
		if (channel == null) return CompletableFuture.failedFuture(new IllegalStateException(texts.resolve(PROBLEMS.gone(), user)));
		if (draft.editing()) return edit(channel, draft, user);

		return channel.sendMessageEmbeds(draft.embed(embeds)).submit().thenApply(sent -> {
			log.info("[Panels] {} posted the embed {} in #{}", user.getId(), sent.getId(), channel.getName());

			return texts.resolve(MESSAGES.posted(channel.getAsMention()), user);
		});
	}

	private CompletableFuture<String> edit(GuildMessageChannel channel, EmbedDraft draft, Fluctlight user) {
		return channel.editMessageEmbedsById(draft.getMessage(), draft.embed(embeds)).submit().thenApply(edited -> {
			log.info("[Panels] {} edited the embed {} in #{}", user.getId(), edited.getId(), channel.getName());

			return texts.resolve(MESSAGES.saved(edited.getJumpUrl()), user);
		});
	}

	// The draft's channel in the server Yui keeps, while Discord gives it.
	private @Nullable GuildMessageChannel channel(EmbedDraft draft) {
		Guild guild = home.guild();

		return guild == null ? null : guild.getChannelById(GuildMessageChannel.class, draft.getChannel());
	}
}
