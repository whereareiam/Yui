package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.fluctlight.FluctlightService;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import me.whereareiam.yui.api.util.Components;
import me.whereareiam.yui.api.util.style.StyleKit;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClearCommand {
	private final FluctlightService fluctlightService;
	private final TextService texts;

	private static final String CONFIRM_LISTENER = "command_clear_confirm";
	private static final String CANCEL_LISTENER = "command_clear_cancel";
	private static final CommandMessages.Clear MESSAGES = new GeneratedCommandMessages().clear();
	private static final CommandErrorMessages ERRORS = new GeneratedCommandErrorMessages();
	private static final Words WORDS = new GeneratedWords();

	@Definition("clear")
	@Command("clear <user>")
	public void onCommand(Interaction interaction, @Argument("user") Fluctlight target) {
		Fluctlight executor = interaction.fluctlight();

		// Check if user is trying to clear their own profile
		if (target.getId() == executor.getId()) {
			interaction.replyCallback()
					.replyEmbeds(StyleKit.embeds().error()
							.setTitle(texts.resolve(ERRORS.validation().sameUser(), executor))
							.build())
					.setEphemeral(true)
					.queue();
			return;
		}

		// Create confirmation embed
		EmbedBuilder embed = StyleKit.embeds().warning();
		embed.setTitle(texts.resolve(MESSAGES.confirmation().title(), executor));
		embed.setDescription(texts.resolve(MESSAGES.confirmation().description(), executor));
		embed.addField(
				texts.resolve(MESSAGES.confirmation().userInfo(), executor),
				String.format("**%s** (`%s`)", target.getAsMention(), target.getId()),
				false
		);

		// Create buttons using the proper Components utility with embedded payload
		var confirmButton = Components.button(ButtonStyle.DANGER, CONFIRM_LISTENER, texts.resolve(WORDS.confirm(), executor), String.valueOf(target.getId()));
		var cancelButton = Components.button(ButtonStyle.SECONDARY, CANCEL_LISTENER, texts.resolve(WORDS.cancel(), executor), String.valueOf(target.getId()));

		// Send the confirmation message with buttons
		interaction.replyCallback()
				.replyEmbeds(embed.build())
				.setEphemeral(true)
				.addComponents(ActionRow.of(confirmButton.getButton(), cancelButton.getButton()))
				.queue();
	}

	@ComponentListener(CONFIRM_LISTENER)
	public void onConfirmButton(Fluctlight fluctlight, ButtonInteractionEvent event) {
		// Defer the edit to avoid timeout
		event.deferEdit().queue();

		// Get the target user ID from the button payload
		String payload = Components.payload(event);
		if (payload == null) {
			event.getHook().editOriginalEmbeds(StyleKit.embeds().error()
							.setTitle(texts.resolve(ERRORS.validation().invalidButton(), fluctlight))
							.build())
					.setComponents()
					.queue();
			return;
		}

		long targetUserId = Long.parseLong(payload);

		var result = fluctlightService.get(targetUserId).map(fluctlightService::clear);

		if (result.isPresent()) {
			Fluctlight target = result.get();
			// Success embed
			EmbedBuilder successEmbed = StyleKit.embeds().success();
			successEmbed.setTitle(texts.resolve(MESSAGES.success().title(), fluctlight));
			successEmbed.setDescription(texts.resolve(MESSAGES.success().description(), fluctlight));
			successEmbed.addField(
					texts.resolve(MESSAGES.success().userInfo(), fluctlight),
					String.format("**%s** (`%s`)", target.getAsMention(), target.getId()),
					false
			);

			event.getHook().editOriginalEmbeds(successEmbed.build())
					.setComponents()
					.queue();
		} else {
			// Use predefined error embed with exception message
			event.getHook().editOriginalEmbeds(StyleKit.embeds().error()
					.setTitle(texts.resolve(ERRORS.exception(), fluctlight))
					.build()).queue();
		}
	}

	@ComponentListener(CANCEL_LISTENER)
	public void onCancelButton(Fluctlight fluctlight, ButtonInteractionEvent event) {
		// Defer the edit to avoid timeout
		event.deferEdit().queue();

		// Show cancellation message
		event.getHook().editOriginalEmbeds(StyleKit.embeds().info()
						.setTitle(texts.resolve(MESSAGES.cancelled().title(), fluctlight))
						.setDescription(texts.resolve(MESSAGES.cancelled().description(), fluctlight))
						.build())
				.setComponents()
				.queue();
	}
}
