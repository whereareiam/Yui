package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Reloads the component's configuration and state.
 * This method is called when the component's configuration
 * need to be reinitialized during runtime.
 * <p>
 * The reload command performs a comprehensive system reload by iterating
 * through all services registered with the ReloadableProvider. This ensures:
 * - Services are reloaded in the same order they were registered
 * - All services implement the Reloadable interface with proper
 * shutdown/cleanup before reinitialization
 * - Clean state management without resource leaks
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReloadCommand {
	private final @NotNull Registry<Reloadable> reloadableRegistry;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	private static final String CONFIRM_LISTENER = "command_reload_confirm";
	private static final String CANCEL_LISTENER = "command_reload_cancel";
	private static final CommandMessages.Reload MESSAGES = new GeneratedCommandMessages().reload();
	private static final Words WORDS = new GeneratedWords();

	@Definition("reload")
	@Command("reload")
	public void onCommand(@NotNull Interaction interaction) {
		Fluctlight fluctlight = interaction.getFluctlight();

		// Create confirmation embed
		EmbedBuilder embed = embeds.warning();
		embed.setTitle(texts.resolve(MESSAGES.confirmation().title(), fluctlight));
		embed.setDescription(texts.resolve(MESSAGES.confirmation().description(), fluctlight));

		// Create buttons
		var confirmButton = interactions.createButton(ButtonStyle.DANGER, CONFIRM_LISTENER, texts.resolve(WORDS.confirm(), fluctlight));
		var cancelButton = interactions.createButton(ButtonStyle.SECONDARY, CANCEL_LISTENER, texts.resolve(WORDS.cancel(), fluctlight));

		// Send the confirmation message with buttons
		interaction.getReplyCallback()
				.replyEmbeds(embed.build())
				.setEphemeral(true)
				.addComponents(ActionRow.of(confirmButton, cancelButton))
				.queue();
	}

	@ComponentListener(CONFIRM_LISTENER)
	public void onConfirmButton(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		// Defer the edit to avoid timeout
		event.deferEdit().queue();

		// Start reload process
		CompletableFuture.runAsync(() -> performReload(event, fluctlight))
				.exceptionally(throwable -> {
					log.error("Error during reload process", throwable);

					event.getHook().editOriginalEmbeds(embeds.error()
									.setTitle(texts.resolve(MESSAGES.error().title(), fluctlight))
									.setDescription(texts.resolve(MESSAGES.error().description(), fluctlight))
									.build())
							.setComponents()
							.queue();
					return null;
				});
	}

	private void performReload(ButtonInteractionEvent event, Fluctlight fluctlight) {
		try {
			log.info("");
			log.info("Reloading components...");

			// Reload all reloadable services in registration order
			log.debug("Reloading all reloadable services...");
			reloadableRegistry.getAll().forEach(reloadable -> {
				try {
					log.debug("Reloading service: {}", reloadable.getClass().getSimpleName());
					reloadable.reload();
					log.debug("Successfully reloaded service: {}", reloadable.getClass().getSimpleName());
				} catch (Exception e) {
					log.error("Failed to reload service: {}", reloadable.getClass().getSimpleName(), e);
				}
			});

			log.info("Reload completed successfully.");
			log.info("");

			// Success embed
			EmbedBuilder successEmbed = embeds.success();
			successEmbed.setTitle(texts.resolve(MESSAGES.success().title(), fluctlight));
			successEmbed.setDescription(texts.resolve(MESSAGES.success().description(), fluctlight));

			// Remove buttons and show success message
			event.getHook()
					.editOriginalEmbeds(successEmbed.build())
					.setComponents()
					.queue();

		} catch (Exception e) {
			log.error("Error during reload process", e);
			event.getHook().editOriginalEmbeds(embeds.error()
							.setTitle(texts.resolve(MESSAGES.error().title(), fluctlight))
							.build())
					.setComponents()
					.queue();
		}
	}

	@ComponentListener(CANCEL_LISTENER)
	public void onCancelButton(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		// Defer the edit to avoid timeout
		event.deferEdit().queue();

		// Show cancellation message and remove buttons
		event.getHook().editOriginalEmbeds(embeds.info()
						.setTitle(texts.resolve(MESSAGES.cancelled().title(), fluctlight))
						.setDescription(texts.resolve(MESSAGES.cancelled().description(), fluctlight))
						.build())
				.setComponents()
				.queue();
	}
}
