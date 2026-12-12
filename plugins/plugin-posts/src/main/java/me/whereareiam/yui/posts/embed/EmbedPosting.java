package me.whereareiam.yui.posts.embed;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.posts.message.CommandMessages;
import me.whereareiam.yui.posts.message.GeneratedCommandMessages;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * What {@code /embed} does once confirmed: posts the embed in its channel, or edits Yui's message with it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmbedPosting {
	private static final CommandMessages.Confirm MESSAGES = new GeneratedCommandMessages().embed().confirm();
	private static final CommandMessages.Problem PROBLEMS = new GeneratedCommandMessages().embed().problem();

	private final @NotNull JDA jda;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@NotNull String label(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		if (draft.editing()) return texts.resolve(MESSAGES.save(), user);

		GuildMessageChannel channel = jda.getChannelById(GuildMessageChannel.class, draft.getChannel());

		return texts.resolve(MESSAGES.post(channel == null ? String.valueOf(draft.getChannel()) : channel.getName()), user);
	}

	@NotNull CompletableFuture<String> confirm(@NotNull EmbedDraft draft, @NotNull Fluctlight user) {
		GuildMessageChannel channel = jda.getChannelById(GuildMessageChannel.class, draft.getChannel());
		if (channel == null) return CompletableFuture.failedFuture(new IllegalStateException(texts.resolve(PROBLEMS.gone(), user)));
		if (draft.editing()) return edit(channel, draft, user);

		return channel.sendMessageEmbeds(draft.embed(embeds)).submit().thenApply(sent -> {
			log.info("[Posts] {} posted the embed {} in #{}", user.getId(), sent.getId(), channel.getName());

			return texts.resolve(MESSAGES.posted(channel.getAsMention()), user);
		});
	}

	private CompletableFuture<String> edit(GuildMessageChannel channel, EmbedDraft draft, Fluctlight user) {
		return channel.editMessageEmbedsById(draft.getMessage(), draft.embed(embeds)).submit().thenApply(edited -> {
			log.info("[Posts] {} edited the embed {} in #{}", user.getId(), edited.getId(), channel.getName());

			return texts.resolve(MESSAGES.saved(edited.getJumpUrl()), user);
		});
	}
}
