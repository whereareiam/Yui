package me.whereareiam.yui.api.language;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;

/**
 * Names every language as its speakers do, for tests, with the emoji it is given.
 */
public final class NativeLanguageNames implements LanguageNames {
	private final @NotNull Map<DiscordLocale, Emoji> emoji;

	/**
	 * Names without emoji.
	 */
	public NativeLanguageNames() {
		this(Map.of());
	}

	/**
	 * @param emoji the emoji of the languages that have one
	 */
	public NativeLanguageNames(@NotNull Map<DiscordLocale, Emoji> emoji) {
		this.emoji = Map.copyOf(emoji);
	}

	@Override
	public @NotNull String name(@NotNull DiscordLocale language, @NotNull Fluctlight reader) {
		return name(language);
	}

	@Override
	public @NotNull String name(@NotNull DiscordLocale language) {
		return language.getNativeName();
	}

	@Override
	public @NotNull Optional<Emoji> emoji(@NotNull DiscordLocale language) {
		return Optional.ofNullable(emoji.get(language));
	}
}
