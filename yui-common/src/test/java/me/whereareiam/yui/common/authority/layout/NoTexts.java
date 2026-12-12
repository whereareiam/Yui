package me.whereareiam.yui.common.authority.layout;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

/**
 * A {@link TextService} that has no text at all, as for a server that names no channel in {@code channels.yml}'s texts.
 */
final class NoTexts implements TextService {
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
}
