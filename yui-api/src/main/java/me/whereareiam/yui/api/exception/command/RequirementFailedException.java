package me.whereareiam.yui.api.exception.command;

import lombok.Getter;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.exception.command.CommandException;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A command's {@code requires:} did not hold for the member who used it. The reply says why: the text of the failed
 * condition's reason (see {@link #reason}), else the command's own {@code denied} text
 * ({@code commands.<command>.denied}), else Yui's.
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
	public @NotNull ExceptionResponse createResponse(
			@NotNull Interaction interaction,
			@NotNull TextService texts,
			@NotNull Embeds embeds
	) {
		CommandErrorMessages.Requirement requirement = new GeneratedCommandErrorMessages().requirement();
		return ExceptionResponse.embed(embeds.error()
				.setTitle(texts.resolve(requirement.title(), interaction.getFluctlight()))
				.setDescription(texts.resolve(description(requirement, texts), interaction.getFluctlight())));
	}

	/**
	 * The text of why a condition failed, when the condition's owner wrote one; a button's {@code requires:} is
	 * answered with it too. The reason {@code NotConnected} of a plugin's condition {@code shop:linked} is the plugin's
	 * text {@code shop.conditions.linked.not-connected}; one of Yui's own conditions is
	 * {@code commands.error.requirement.reasons.<condition>.<reason>}.
	 *
	 * @param verdict a verdict that did not pass
	 * @param texts   Yui's texts
	 * @return the reason's text, empty when the condition gave no reason or nobody wrote its text
	 */
	public static @NotNull Optional<Message> reason(@NotNull Verdict verdict, @NotNull TextService texts) {
		if (!(verdict instanceof Verdict.Failed failed) || failed.key().isEmpty()) return Optional.empty();

		Message reason = text(failed.key().get()).with(values(failed.reason().orElseThrow().values()));

		return texts.has(reason) ? Optional.of(reason) : Optional.empty();
	}

	// A plugin's condition is named with its id, and every text of a plugin starts with that id.
	private static Message text(String key) {
		int plugin = key.indexOf(':');
		if (plugin < 0) return new GeneratedCommandErrorMessages().requirement().reasons(key);

		return Message.of(key.substring(0, plugin) + ".conditions." + key.substring(plugin + 1));
	}

	// The failed condition's reason when its owner wrote one, else the command's own denied text, else Yui's.
	private Message description(CommandErrorMessages.Requirement requirement, TextService texts) {
		return reason(verdict, texts).orElseGet(() -> {
			Message denied = Message.of("commands." + command + ".denied");

			return texts.has(denied) ? denied : requirement.description();
		});
	}

	private static Map<String, Value> values(Map<String, ?> values) {
		Map<String, Value> typed = new LinkedHashMap<>();
		values.forEach((name, value) -> typed.put(name, Value.text(String.valueOf(value))));

		return typed;
	}
}
