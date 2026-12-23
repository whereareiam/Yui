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

/**
 * A {@link TextService} that has no text at all, as for a server that writes none of the texts asked about; each
 * message resolves to its key.
 */
public final class NoTexts implements TextService {
	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull DiscordLocale locale) {
		return message.getKey();
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull Fluctlight reader) {
		return message.getKey();
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, long user) {
		return message.getKey();
	}

	@Override
	public @NotNull String resolve(@NotNull Message message) {
		return message.getKey();
	}

	@Override
	public boolean has(@NotNull Message message) {
		return false;
	}

	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return content.getSource();
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return content.getSource();
	}

	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return content.getSource();
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return content.getSource();
	}

	@Override
	public @NotNull DiscordLocale language(long user) {
		return DiscordLocale.ENGLISH_US;
	}

	@Override
	public @NotNull List<String> faults(@NotNull Content content, @NotNull Predicate<String> known) {
		return List.of();
	}
}
