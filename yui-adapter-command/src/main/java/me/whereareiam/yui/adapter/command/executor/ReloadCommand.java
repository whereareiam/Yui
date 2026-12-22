package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.dialog.Confirmation;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.installation.api.Reloads;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * {@code /yui reload}: once the one who asked confirms, reloads the server, away from Discord's thread. In the host's own
 * server that is the installation too, with every other server.
 */
@Component
@RequiredArgsConstructor
public class ReloadCommand {
	private static final CommandMessages.Reload MESSAGES = new GeneratedCommandMessages().reload();

	private final @NotNull Reloads reloads;
	private final @NotNull DialogService dialogs;
	private final @NotNull TextService texts;

	@Definition("reload")
	@Command("reload")
	public void onCommand(@NotNull Interaction interaction) {
		Fluctlight member = interaction.getFluctlight();

		dialogs.confirm(interaction.getReplyCallback(), member, Confirmation.builder()
				.title(texts.resolve(MESSAGES.confirmation().title(), member))
				.text(texts.resolve(MESSAGES.confirmation().description(), member))
				.onConfirm(() -> CompletableFuture.runAsync(reloads::all).thenApply(done -> texts.resolve(MESSAGES.success(), member)))
				.build());
	}
}
