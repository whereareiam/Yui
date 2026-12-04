package me.whereareiam.yui.adapter.command.executor.language;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.executor.language.LanguageChoice;
import me.whereareiam.yui.adapter.command.message.CommandMessages;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code /language}: a member picks their primary language, then any additional ones, each change made as it is
 * picked. The screens are {@link LanguageChoice}'s; this class answers the command and its buttons and changes the
 * member's languages through {@link FluctlightService}, which gives and takes the languages' roles.
 */
@Component
@RequiredArgsConstructor
public class LanguageCommand {
	private static final CommandMessages.Language MESSAGES = new GeneratedCommandMessages().language();

	private final @NotNull FluctlightService fluctlightService;
	private final @NotNull LanguageChoice choice;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;

	@Definition("language")
	@Command("language")
	public void onCommand(@NotNull Interaction interaction) {
		choice.showPrimary(interaction.getReplyCallback(), interaction.getFluctlight(), false);
	}

	@ComponentListener(LanguageChoice.SELECT_PRIMARY_LISTENER)
	public void onSelectPrimaryLanguage(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		String payload = interactions.getPayload(event);
		if (payload == null || payload.isBlank()) {
			event.deferEdit().queue();
			return;
		}

		DiscordLocale selectedLanguage = DiscordLocale.from(payload);

		// Picking a primary language starts the choice over. The new primary leaves the additional languages with the
		// change itself, so its role is never taken away in between.
		Fluctlight changed = fluctlight;
		for (DiscordLocale language : fluctlight.getAdditionalLanguages())
			if (language != selectedLanguage)
				changed = fluctlightService.removeAdditionalLanguage(changed, language);

		changed = fluctlightService.changePrimaryLanguage(changed, selectedLanguage);

		choice.showPrimary(event, changed, true);
	}

	@ComponentListener(LanguageChoice.CONTINUE_LISTENER)
	public void onContinue(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		choice.showAdditional(event, fluctlight);
	}

	@ComponentListener(LanguageChoice.SELECT_ADDITIONAL_LISTENER)
	public void onSelectAdditionalLanguage(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		String payload = interactions.getPayload(event);
		if (payload == null || payload.isBlank()) {
			event.deferEdit().queue();
			return;
		}

		DiscordLocale selectedLanguage = DiscordLocale.from(payload);
		Fluctlight changed = fluctlightService.addAdditionalLanguage(fluctlight, selectedLanguage);

		choice.showAdditional(event, changed);
	}

	@ComponentListener(LanguageChoice.CONFIRM_LISTENER)
	public void onConfirm(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		EmbedBuilder embed = embeds.success().setTitle(texts.resolve(MESSAGES.success().title(), fluctlight));
		event.editMessageEmbeds(embed.build())
				.setComponents()
				.queue();
	}

	@ComponentListener(LanguageChoice.CANCEL_LISTENER)
	public void onCancel(@NotNull Fluctlight fluctlight, @NotNull ButtonInteractionEvent event) {
		event.editMessageEmbeds(embeds.info()
						.setTitle(texts.resolve(MESSAGES.cancelled().title(), fluctlight))
						.build())
				.setComponents()
				.queue();
	}
}
