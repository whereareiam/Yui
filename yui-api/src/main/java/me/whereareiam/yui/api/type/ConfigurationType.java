package me.whereareiam.yui.api.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * The format Yui's configuration files are written in, with the extension a file of it has. Yui reads it once, at
 * start, through {@link me.whereareiam.yui.api.config.ConfigurationTypeResolver}, and every file is read in it.
 */
@Getter
@RequiredArgsConstructor
public enum ConfigurationType {
	/**
	 * YAML configuration format with .yml extension
	 */
	YAML(".yml"),

	/**
	 * JSON configuration format with .json extension
	 */
	JSON(".json");

	private final String extension;

	/**
	 * Finds the format a data folder names in its {@code type=<word>} marker file, in any case ({@code yaml} or
	 * {@code YAML}).
	 *
	 * @param word the word after {@code type=}
	 * @return the format of that word
	 * @throws IllegalArgumentException if no format has that word
	 */
	public static @NotNull ConfigurationType fromWord(@NotNull String word) {
		return valueOf(word.toUpperCase(Locale.ROOT));
	}
}
