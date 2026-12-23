package me.whereareiam.yui.common.panel.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.EmbedComposer;
import me.whereareiam.yui.api.panel.type.PanelStyle;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Yui's {@link EmbedComposer}, for {@code /embed}: posts a message as Yui in the channel it is used in, or, given the
 * link of a message Yui posted in the server it keeps, edits it; both through a dialog with a preview.
 */
@Component
@RequiredArgsConstructor
public class DefaultEmbedComposer implements EmbedComposer {
	private static final EmbedMessages.Problem PROBLEMS = new GeneratedEmbedMessages().problem();
	private static final Pattern LINK =
			Pattern.compile("https://(?:ptb\\.|canary\\.)?discord(?:app)?\\.com/channels/(\\d+)/(\\d+)/(\\d+)/?");

	private final @NotNull DialogService dialogs;
	private final @NotNull TextPage text;
	private final @NotNull LookPage look;
	private final @NotNull EmbedPosting posting;
	private final @NotNull Embeds embeds;
	private final @NotNull Replies replies;
	private final @NotNull HomeGuild home;

	@Override
	public void compose(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @Nullable String link) {
		if (link == null || link.isBlank()) {
			open(interaction, user, new EmbedDraft(interaction.getChannelIdLong(), 0));
			return;
		}

		Matcher matcher = LINK.matcher(link.trim());
		Guild guild = home.guild();
		if (!matcher.matches() || guild == null || !guild.getId().equals(matcher.group(1))) {
			replies.error(interaction, PROBLEMS.link());
			return;
		}

		GuildMessageChannel channel = guild.getChannelById(GuildMessageChannel.class, matcher.group(2));
		if (channel == null) {
			replies.error(interaction, PROBLEMS.gone());
			return;
		}

		channel.retrieveMessageById(matcher.group(3)).queue(
				message -> edit(interaction, user, message),
				failure -> replies.error(interaction, PROBLEMS.gone())
		);
	}

	private void edit(IReplyCallback interaction, Fluctlight user, Message message) {
		if (!message.getAuthor().equals(message.getJDA().getSelfUser())) {
			replies.error(interaction, PROBLEMS.foreign());
			return;
		}

		EmbedDraft draft = new EmbedDraft(message.getChannelIdLong(), message.getIdLong());
		message.getEmbeds().stream().findFirst().ifPresent(embed -> fill(draft, embed));
		open(interaction, user, draft);
	}

	private void fill(EmbedDraft draft, MessageEmbed embed) {
		draft.setTitle(embed.getTitle());
		draft.setText(embed.getDescription());
		if (embed.getImage() != null) draft.setImage(embed.getImage().getUrl());

		Arrays.stream(PanelStyle.values())
				.filter(style -> style.embed(embeds).build().getColorRaw() == embed.getColorRaw())
				.findFirst()
				.ifPresent(draft::setStyle);
	}

	private void open(IReplyCallback interaction, Fluctlight user, EmbedDraft draft) {
		dialogs.open(interaction, user, new EmbedDialog(draft, List.of(text, look), posting, embeds));
	}
}
