package me.whereareiam.yui.adapter.command.fluctlight;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.context.CommandInput;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.incendo.cloud.discord.jda6.JDAInteraction;
import org.incendo.cloud.discord.slash.NullableParser;
import org.incendo.cloud.parser.ArgumentParseResult;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;

/**
 * Parser that converts a JDA User argument to a Fluctlight.
 * <p>
 * This parser follows the same pattern as JDAParser, extracting the User from OptionMapping
 * and converting it to a Fluctlight using FluctlightService.
 */
@Component
@RequiredArgsConstructor
public class FluctlightParser extends NullableParser<Interaction, Fluctlight> {
	private final @NotNull FluctlightService fluctlightService;

	@Override
	public @NotNull CompletableFuture<ArgumentParseResult<Fluctlight>> parseNullable(
			@NotNull CommandContext<Interaction> commandContext,
			@NotNull CommandInput commandInput
	) {
		// Get the JDAInteraction from context (Cloud stores it there)
		JDAInteraction jdaInteraction = commandContext.get(JDA6CommandManager.CONTEXT_JDA_INTERACTION);
		String optionName = commandInput.readString();

		ArgumentParseResult<Fluctlight> result = jdaInteraction.getOptionMapping(optionName)
				.map(this::fluctlight)
				.orElseGet(() -> ArgumentParseResult.failure(
						new IllegalArgumentException("Option mapping not found for '" + optionName + "'")
				));

		return CompletableFuture.completedFuture(result);
	}

	/**
	 * The member an option names. An option that holds no user fails with {@link IllegalStateException}, a user Discord
	 * does not know with {@link NoSuchElementException}, and a failed request to Discord with
	 * {@link ErrorResponseException}.
	 */
	private ArgumentParseResult<Fluctlight> fluctlight(OptionMapping mapping) {
		try {
			Fluctlight fluctlight = fluctlightService.get(mapping.getAsUser().getIdLong()).orElseThrow();

			return ArgumentParseResult.success(fluctlight);
		} catch (IllegalStateException | NoSuchElementException | ErrorResponseException e) {
			return ArgumentParseResult.failure(e);
		}
	}
}
