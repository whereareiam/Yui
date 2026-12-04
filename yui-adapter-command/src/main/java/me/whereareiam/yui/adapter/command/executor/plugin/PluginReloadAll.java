package me.whereareiam.yui.adapter.command.executor.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.exception.ExtensionException;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.adapter.command.executor.plugin.view.PluginOverview;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.PluginMessages;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Reloading every running plugin from {@code /plugin}'s overview: asks first, then reloads them one after another away
 * from Discord's thread and shows the overview again, or that the reload failed.
 */
@Component
@RequiredArgsConstructor
class PluginReloadAll {
	private static final PluginMessages.ReloadAll MESSAGES = new GeneratedCommandMessages().plugin().action().reload();
	private static final Words WORDS = new GeneratedWords();

	private final @NotNull PluginManager pluginManager;
	private final @NotNull PluginOverview overview;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	/**
	 * Asks the member to confirm, in the deferred button's message.
	 *
	 * @param event      the reload button's interaction
	 * @param fluctlight the member
	 */
	void ask(@NotNull ButtonInteractionEvent event, @NotNull Fluctlight fluctlight) {
		long fluctlightId = fluctlight.getId();

		EmbedBuilder embed = embeds.warning();
		embed.setTitle(texts.resolve(MESSAGES.confirmation().title(), fluctlightId));
		embed.setDescription(texts.resolve(MESSAGES.confirmation().description(), fluctlightId));

		String confirmLabel = texts.resolve(WORDS.confirm(), fluctlightId);
		String cancelLabel = texts.resolve(WORDS.cancel(), fluctlightId);
		Button confirm = interactions.createButton(ButtonStyle.DANGER, PluginListeners.RELOAD_ALL_CONFIRM, confirmLabel);
		Button cancel = interactions.createButton(ButtonStyle.SECONDARY, PluginListeners.RELOAD_ALL_CANCEL, cancelLabel);

		event.getHook()
				.editOriginalEmbeds(embed.build())
				.setComponents(ActionRow.of(confirm, cancel))
				.queue();
	}

	/**
	 * Reloads every running plugin, then shows the overview, or that a reload failed.
	 *
	 * @param event      the confirm button's interaction, deferred
	 * @param fluctlight the member
	 */
	void reload(@NotNull ButtonInteractionEvent event, @NotNull Fluctlight fluctlight) {
		CompletableFuture.runAsync(() -> {
			try {
				for (InstalledExtension plugin : pluginManager.plugins())
					if (plugin.getState() == ExtensionState.ENABLED) pluginManager.reload(plugin.getId());

				// After successful reload, show the main embed with category controls
				event.getHook()
						.editOriginalEmbeds(overview.embed(fluctlight).build())
						.setComponents(overview.controls(fluctlight))
						.queue();
			} catch (ExtensionException e) {
				failed(event, fluctlight.getId());
			}
		});
	}

	/**
	 * Shows that nothing was reloaded.
	 *
	 * @param event        the cancel button's interaction, deferred
	 * @param fluctlightId the member's id, whose language the texts are in
	 */
	void cancel(@NotNull ButtonInteractionEvent event, long fluctlightId) {
		EmbedBuilder cancelled = embeds.secondary();
		cancelled.setTitle(texts.resolve(MESSAGES.cancelled().title(), fluctlightId));
		cancelled.setDescription(texts.resolve(MESSAGES.cancelled().description(), fluctlightId));

		event.getHook()
				.editOriginalEmbeds(cancelled.build())
				.setComponents()
				.queue();
	}

	private void failed(ButtonInteractionEvent event, long fluctlightId) {
		EmbedBuilder error = embeds.error();
		error.setTitle(texts.resolve(MESSAGES.error().title(), fluctlightId));
		error.setDescription(texts.resolve(MESSAGES.error().description(), fluctlightId));

		event.getHook()
				.editOriginalEmbeds(error.build())
				.setComponents()
				.queue();
	}
}
