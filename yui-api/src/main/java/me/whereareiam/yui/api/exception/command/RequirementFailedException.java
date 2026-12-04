package me.whereareiam.yui.api.exception.command;

import lombok.Getter;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.exception.command.base.CommandException;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.util.style.StyleKit;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A command's {@code requires:} did not hold for the member who used it. The reply says why: the text of the failed
 * condition's reason ({@code commands.error.requirement.reasons.<key>}), else the command's own {@code denied}
 * text ({@code commands.<command>.denied}), else Yui's.
 */
@Getter
public class RequirementFailedException extends CommandException {
	private final @NotNull String command;
	private final @NotNull Verdict verdict;

	public RequirementFailedException(@NotNull String command, @NotNull Verdict verdict) {
		super("The requirements of " + command + " do not hold: " + verdict);
		this.command = command;
		this.verdict = verdict;
	}

	@Override
	public @NotNull ExceptionResponse createResponse(@NotNull Interaction interaction, @NotNull TextService texts) {
		CommandErrorMessages.Requirement requirement = new GeneratedCommandErrorMessages().requirement();
		return ExceptionResponse.embed(StyleKit.embeds().error()
				.setTitle(texts.resolve(requirement.title(), interaction.fluctlight()))
				.setDescription(texts.resolve(description(requirement, texts), interaction.fluctlight())));
	}

	// The failed condition's reason when its owner wrote one, else the command's own denied text, else Yui's.
	private Message description(CommandErrorMessages.Requirement requirement, TextService texts) {
		if (verdict instanceof Verdict.Failed failed && failed.key().isPresent()) {
			Message reason = requirement.reasons(failed.key().get()).with(values(failed.reason().orElseThrow().values()));
			if (texts.has(reason)) return reason;
		}

		Message denied = Message.of("commands." + command + ".denied");
		return texts.has(denied) ? denied : requirement.description();
	}

	private static Map<String, Value> values(Map<String, ?> values) {
		Map<String, Value> typed = new LinkedHashMap<>();
		values.forEach((name, value) -> typed.put(name, Value.text(String.valueOf(value))));

		return typed;
	}
}
