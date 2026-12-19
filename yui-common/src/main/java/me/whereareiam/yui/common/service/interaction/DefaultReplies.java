package me.whereareiam.yui.common.service.interaction;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Yui's {@link Replies}: the text in the language of the one who used the command or component, in an embed of its
 * kind, as a reply only they see, or a follow-up once the interaction was answered.
 */
@Component
@RequiredArgsConstructor
public class DefaultReplies implements Replies {
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public void success(@NotNull IReplyCallback interaction, @NotNull Message text) {
		reply(interaction, embeds.success(), text);
	}

	@Override
	public void info(@NotNull IReplyCallback interaction, @NotNull Message text) {
		reply(interaction, embeds.info(), text);
	}

	@Override
	public void warning(@NotNull IReplyCallback interaction, @NotNull Message text) {
		reply(interaction, embeds.warning(), text);
	}

	@Override
	public void error(@NotNull IReplyCallback interaction, @NotNull Message text) {
		reply(interaction, embeds.error(), text);
	}

	@Override
	public void show(@NotNull IReplyCallback interaction, @NotNull MessageEmbed embed) {
		if (interaction.isAcknowledged()) interaction.getHook().sendMessageEmbeds(embed).setEphemeral(true).queue();
		else interaction.replyEmbeds(embed).setEphemeral(true).queue();
	}

	private void reply(IReplyCallback interaction, EmbedBuilder kind, Message text) {
		show(interaction, kind.setDescription(texts.resolve(text, interaction.getUser().getIdLong())).build());
	}
}
