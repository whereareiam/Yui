package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.dialog.Confirmation;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * {@code /yui reload}: once the one who asked confirms, reloads every {@link Reloadable} of Yui and its running
 * plugins away from Discord's thread, in the order of their {@link Reloadable.Stage}: the files first, then the names
 * others refer to, then what uses them. One that fails is logged and the others still reload.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReloadCommand {
	private static final CommandMessages.Reload MESSAGES = new GeneratedCommandMessages().reload();

	private final @NotNull Registry<Reloadable> reloadableRegistry;
	private final @NotNull DialogService dialogs;
	private final @NotNull TextService texts;

	@Definition("reload")
	@Command("reload")
	public void onCommand(@NotNull Interaction interaction) {
		Fluctlight member = interaction.getFluctlight();

		dialogs.confirm(interaction.getReplyCallback(), member, Confirmation.builder()
				.title(texts.resolve(MESSAGES.confirmation().title(), member))
				.text(texts.resolve(MESSAGES.confirmation().description(), member))
				.onConfirm(() -> CompletableFuture.runAsync(this::reloadAll).thenApply(done -> texts.resolve(MESSAGES.success(), member)))
				.build());
	}

	private void reloadAll() {
		log.info("Reloading components...");
		reloadableRegistry.getAll().forEach(this::reload);
		log.info("Reload completed.");
	}

	private void reload(Reloadable reloadable) {
		String name = reloadable.getClass().getSimpleName();
		try {
			reloadable.reload();
			log.debug("Reloaded {}", name);
		} catch (Exception failure) {
			log.error("Failed to reload {}", name, failure);
		}
	}
}
