package me.whereareiam.yui.assistant.conversation.stage.standin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Yui's texts in a conversation: a command's description as {@code rules.yml} has it, and every other text by its key.
 */
@RequiredArgsConstructor
public final class CommandDescriptions implements TextService {
	private final TextService keys = new KeyTextService();
	private final @NotNull Map<String, String> commands;

	@Override
	public @NotNull String resolve(@NotNull Message message) {
		return commands.entrySet().stream()
				.filter(command -> CommandTexts.of(CommandTexts.CORE, command.getKey()).description().getKey().equals(message.getKey()))
				.map(Map.Entry::getValue)
				.findFirst()
				.orElseGet(() -> keys.resolve(message));
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull DiscordLocale locale) {
		return resolve(message);
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull Fluctlight reader) {
		return resolve(message);
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, long user) {
		return resolve(message);
	}

	@Override
	public boolean has(@NotNull Message message) {
		return true;
	}

	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return keys.resolve(content, values);
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return keys.plain(content, values);
	}

	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return keys.resolve(content, values, locale);
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return keys.plain(content, values, locale);
	}

	@Override
	public @NotNull DiscordLocale language(long user) {
		return keys.language(user);
	}

	@Override
	public @NotNull List<String> faults(@NotNull Content content, @NotNull Predicate<String> known) {
		return keys.faults(content, known);
	}
}
