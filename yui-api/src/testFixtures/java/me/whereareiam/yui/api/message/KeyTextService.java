package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves every message to its key and the values it inserts as plain text, in every locale, such as
 * {@code audit.member.kick.description <@42>}: for tests that need a text service and read no wording, only what
 * went into it.
 */
public final class KeyTextService implements TextService {
	private static final Pattern PLAIN = Pattern.compile("\\{([A-Za-z_][\\w.]*)}");

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull DiscordLocale locale) {
		return text(message);
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull Fluctlight reader) {
		return text(message);
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, long user) {
		return text(message);
	}

	@Override
	public @NotNull String resolve(@NotNull Message message) {
		return text(message);
	}

	@Override
	public boolean has(@NotNull Message message) {
		return true;
	}

	/**
	 * Inserts the values a content names plainly, such as {@code {project}}, and leaves the rest of it as written.
	 */
	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return fill(content, values);
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return fill(content, values);
	}

	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return fill(content, values);
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return fill(content, values);
	}

	@Override
	public @NotNull DiscordLocale language(long user) {
		return DiscordLocale.ENGLISH_US;
	}

	@Override
	public @NotNull List<String> faults(@NotNull Content content, @NotNull Predicate<String> known) {
		return List.of();
	}

	private static String fill(Content content, Map<String, ? extends Value> values) {
		return PLAIN.matcher(content.getSource()).replaceAll(match -> {
			Value value = values.get(match.group(1));
			return Matcher.quoteReplacement(value == null ? match.group() : value.plain());
		});
	}

	private static String text(Message message) {
		StringBuilder text = new StringBuilder(message.getKey());
		message.getValues().values().forEach(value -> text.append(' ').append(value.plain()));

		return text.toString();
	}
}
