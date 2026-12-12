package me.whereareiam.yui.posts.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.posts.api.type.PostStyle;
import me.whereareiam.yui.posts.message.CommandMessages;
import me.whereareiam.yui.posts.message.GeneratedCommandMessages;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code /embed}: posts a message as Yui in the channel it is used in, or, given the link of a message Yui posted,
 * edits it; both through a dialog with a preview.
 */
@Component
@RequiredArgsConstructor
public class EmbedCommand {
	private static final CommandMessages.Problem PROBLEMS = new GeneratedCommandMessages().embed().problem();
	private static final Pattern LINK =
			Pattern.compile("https://(?:ptb\\.|canary\\.)?discord(?:app)?\\.com/channels/(\\d+)/(\\d+)/(\\d+)/?");

	private final DialogService dialogs;
	private final TextPage text;
	private final LookPage look;
	private final EmbedPosting posting;
	private final TextService texts;
	private final Embeds embeds;

	@Definition("embed")
	@Command("embed [message]")
	public void onCommand(@NotNull Interaction interaction, @Optional @Argument("message") @Nullable String link) {
		IReplyCallback reply = Objects.requireNonNull(interaction.getReplyCallback(), "replyCallback");
		Fluctlight user = interaction.getFluctlight();
		if (link == null || link.isBlank()) {
			open(reply, user, new EmbedDraft(reply.getChannelIdLong(), 0));
			return;
		}

		Matcher matcher = LINK.matcher(link.trim());
		if (!matcher.matches() || interaction.getGuild() == null || !interaction.getGuild().getId().equals(matcher.group(1))) {
			refuse(reply, user, PROBLEMS.link());
			return;
		}

		GuildMessageChannel channel = interaction.getGuild().getChannelById(GuildMessageChannel.class, matcher.group(2));
		if (channel == null) {
			refuse(reply, user, PROBLEMS.gone());
			return;
		}

		channel.retrieveMessageById(matcher.group(3)).queue(
				message -> edit(reply, user, message),
				failure -> refuse(reply, user, PROBLEMS.gone())
		);
	}

	private void edit(IReplyCallback reply, Fluctlight user, Message message) {
		if (!message.getAuthor().equals(message.getJDA().getSelfUser())) {
			refuse(reply, user, PROBLEMS.foreign());
			return;
		}

		EmbedDraft draft = new EmbedDraft(message.getChannelIdLong(), message.getIdLong());
		message.getEmbeds().stream().findFirst().ifPresent(embed -> fill(draft, embed));
		open(reply, user, draft);
	}

	private void fill(EmbedDraft draft, MessageEmbed embed) {
		draft.setTitle(embed.getTitle());
		draft.setText(embed.getDescription());
		if (embed.getImage() != null) draft.setImage(embed.getImage().getUrl());

		Arrays.stream(PostStyle.values())
				.filter(style -> style.embed(embeds).build().getColorRaw() == embed.getColorRaw())
				.findFirst()
				.ifPresent(draft::setStyle);
	}

	private void open(IReplyCallback reply, Fluctlight user, EmbedDraft draft) {
		dialogs.open(reply, user, new EmbedDialog(draft, List.of(text, look), posting, embeds));
	}

	private void refuse(IReplyCallback reply, Fluctlight user, me.whereareiam.semantica.Message problem) {
		reply.replyEmbeds(embeds.error().setDescription(texts.resolve(problem, user)).build()).setEphemeral(true).queue();
	}
}
