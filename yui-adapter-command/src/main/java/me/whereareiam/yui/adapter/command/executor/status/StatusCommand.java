package me.whereareiam.yui.adapter.command.executor.status;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.StatusMessages;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * {@code /status}: what Yui runs with, for whoever looks after it. Its fields list the installed plugins and their
 * states ({@link PluginListing}) and show the runtime ({@link RuntimeFields}). {@code /status <file>} tells which file
 * each setting of a configuration file comes from ({@link OriginsListing}).
 */
@Component
@RequiredArgsConstructor
public class StatusCommand {
	private static final StatusMessages MESSAGES = new GeneratedCommandMessages().status();

	private final @NotNull PluginListing plugins;
	private final @NotNull RuntimeFields runtime;
	private final @NotNull OriginsListing origins;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Definition("status")
	@Command("status [file]")
	public void onCommand(@NotNull Interaction interaction, @Optional @Argument("file") @Nullable String file) {
		Fluctlight fluctlight = interaction.getFluctlight();

		EmbedBuilder embed = embeds.info();
		if (file == null || file.isBlank()) overview(embed, fluctlight);
		else origins.addTo(embed, file.trim(), fluctlight);

		interaction.getReplyCallback()
				.replyEmbeds(embed.build())
				.setEphemeral(true)
				.queue();
	}

	private void overview(EmbedBuilder embed, Fluctlight fluctlight) {
		embed.setTitle(texts.resolve(MESSAGES.overview().title(), fluctlight));
		embed.setDescription(texts.resolve(MESSAGES.overview().description(), fluctlight));
		plugins.addTo(embed, fluctlight);
		runtime.addTo(embed, fluctlight);
	}
}
