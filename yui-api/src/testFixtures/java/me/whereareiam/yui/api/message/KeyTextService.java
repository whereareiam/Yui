package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

/**
 * Resolves every message to its key and the values it inserts as plain text, in every locale, such as
 * {@code audit.member.kick.description <@42>}: for tests that need a text service and read no wording, only what
 * went into it.
 */
public final class KeyTextService implements TextService {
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

	private static String text(Message message) {
		StringBuilder text = new StringBuilder(message.getKey());
		message.getValues().values().forEach(value -> text.append(' ').append(value.plain()));

		return text.toString();
	}
}
