package me.whereareiam.yui.adapter.command.fluctlight;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.service.FluctlightService;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.discord.jda6.JDAInteraction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Mapper that converts Cloud's JDAInteraction to our Interaction.
 * <p>
 * This mapper is used by Cloud's JDA6CommandManager to convert the internal
 * JDAInteraction to our Interaction sender type.
 */
@Component
@RequiredArgsConstructor
public class FluctlightInteractionMapper implements JDAInteraction.InteractionMapper<Interaction> {
	private final @NotNull FluctlightService fluctlightService;

	@Override
	public @NonNull Interaction map(@NonNull JDAInteraction cloudInteraction) {
		long userId = cloudInteraction.user().getIdLong();
		var fluctlight = fluctlightService.get(userId).orElseThrow();

		return new Interaction(
				fluctlight,
				cloudInteraction.guild(),
				cloudInteraction.interactionEvent(),
				cloudInteraction.replyCallback(),
				cloudInteraction.optionMappings()
		);
	}
}

