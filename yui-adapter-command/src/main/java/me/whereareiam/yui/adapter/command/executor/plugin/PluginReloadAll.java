package me.whereareiam.yui.adapter.command.executor.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.exception.ExtensionException;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.PluginMessages;
import me.whereareiam.yui.api.dialog.Confirmation;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Reloading every running plugin from {@code /plugin}'s overview: asks first, then reloads them one after another away
 * from Discord's thread. A plugin that fails to reload stops the rest, and the member reads why.
 */
@Component
@RequiredArgsConstructor
class PluginReloadAll {
	private static final PluginMessages.ReloadAll MESSAGES = new GeneratedCommandMessages().plugin().action().reload();

	private final @NotNull PluginManager pluginManager;
	private final @NotNull DialogService dialogs;
	private final @NotNull TextService texts;

	/**
	 * Asks the member to confirm, in a reply only they see.
	 *
	 * @param event      the reload button's interaction, not answered yet
	 * @param fluctlight the member
	 */
	void ask(@NotNull ButtonInteractionEvent event, @NotNull Fluctlight fluctlight) {
		dialogs.confirm(event, fluctlight, Confirmation.builder()
				.title(texts.resolve(MESSAGES.confirmation().title(), fluctlight))
				.text(texts.resolve(MESSAGES.confirmation().description(), fluctlight))
				.onConfirm(() -> CompletableFuture.supplyAsync(() -> reload(fluctlight)))
				.build());
	}

	private String reload(Fluctlight fluctlight) {
		try {
			for (InstalledExtension plugin : pluginManager.plugins())
				if (plugin.getState() == ExtensionState.ENABLED) pluginManager.reload(plugin.getId());
		} catch (ExtensionException failure) {
			throw new CompletionException(failure);
		}

		return texts.resolve(MESSAGES.success(), fluctlight);
	}
}
