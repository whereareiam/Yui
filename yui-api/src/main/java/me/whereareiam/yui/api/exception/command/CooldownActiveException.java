package me.whereareiam.yui.api.exception.command;

import lombok.Getter;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.exception.command.CommandException;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import org.jetbrains.annotations.NotNull;

/**
 * A member used a command again before its cooldown ended.
 */
@Getter
public class CooldownActiveException extends CommandException {
	private final long secondsLeft;

	public CooldownActiveException(long secondsLeft) {
		super("The command's cooldown has " + secondsLeft + " seconds left");
		this.secondsLeft = secondsLeft;
	}

	@Override
	public @NotNull ExceptionResponse createResponse(
			@NotNull Interaction interaction,
			@NotNull TextService texts,
			@NotNull Embeds embeds
	) {
		CommandErrorMessages.Cooldown cooldown = new GeneratedCommandErrorMessages().cooldown();
		return ExceptionResponse.embed(embeds.warning()
				.setTitle(texts.resolve(cooldown.title(), interaction.getFluctlight()))
				.setDescription(texts.resolve(cooldown.description(secondsLeft), interaction.getFluctlight())));
	}
}
