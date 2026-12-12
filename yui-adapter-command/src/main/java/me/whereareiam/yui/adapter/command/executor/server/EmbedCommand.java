package me.whereareiam.yui.adapter.command.executor.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.panel.EmbedComposer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * {@code /embed}: posts a message as Yui in the channel it is used in, or, given the link of a message Yui posted,
 * edits it; both through a dialog with a preview.
 */
@Component
@RequiredArgsConstructor
public class EmbedCommand {
	private final @NotNull EmbedComposer composer;

	@Definition("embed")
	@Command("embed [message]")
	public void onCommand(@NotNull Interaction interaction, @Optional @Argument("message") @Nullable String link) {
		composer.compose(Objects.requireNonNull(interaction.getReplyCallback(), "replyCallback"), interaction.getFluctlight(), link);
	}
}
