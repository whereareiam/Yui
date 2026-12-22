package me.whereareiam.yui.api.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Pattern;

/**
 * An id the server owner writes in a file, which names texts, buttons or other ids: lower-case letters, digits and
 * {@code -}, starting with a letter or digit ({@code winter-event}, {@code faq2}). A model that holds one as a field
 * or a map key is checked as the file is read, so a wrong id stops the read with the id and its file.
 *
 * <pre>{@code
 * public class Topic {
 *     private final ConfigId group;
 * }
 * Map<ConfigId, Topic> topics;
 * }</pre>
 */
@EqualsAndHashCode
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConfigId implements Comparable<ConfigId> {
	private static final Pattern PATTERN = Pattern.compile("[a-z0-9][a-z0-9-]*");

	/**
	 * The rule an id follows, as a sentence for a message.
	 */
	public static final String RULE = "an id holds only lower-case letters, digits and -, and starts with a letter or digit";

	private final @NotNull String value;

	/**
	 * @param value the id as written
	 * @return the id
	 * @throws IllegalArgumentException when the value is not of the allowed letters
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull ConfigId of(@NotNull String value) {
		if (!isValid(value)) throw new IllegalArgumentException("'" + value + "' is no id: " + RULE);

		return new ConfigId(value);
	}

	/**
	 * @param value a value
	 * @return whether it is written as an id
	 */
	public static boolean isValid(@NotNull String value) {
		return PATTERN.matcher(value).matches();
	}

	@Override
	public int compareTo(@NotNull ConfigId other) {
		return value.compareTo(other.value);
	}

	/**
	 * @return the id as written
	 */
	@JsonValue
	@Override
	public @NotNull String toString() {
		return value;
	}
}
