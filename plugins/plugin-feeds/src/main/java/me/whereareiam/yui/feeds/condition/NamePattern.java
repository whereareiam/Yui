package me.whereareiam.yui.feeds.condition;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A name a condition lists, which matches in any case, and in which a star stands for any characters, such as
 * {@code whereareiam/} followed by a star for every project of the account.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class NamePattern {
	private final @NotNull String text;
	private final @NotNull Pattern pattern;

	/**
	 * @param text the name as the file writes it
	 * @return the pattern
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull NamePattern of(@NotNull String text) {
		List<String> quoted = Arrays.stream(text.split("\\*", -1)).map(Pattern::quote).toList();

		return new NamePattern(text, Pattern.compile(String.join(".*", quoted), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
	}

	/**
	 * @param name a name, or null for an event without one
	 * @return whether the pattern matches it
	 */
	public boolean matches(@Nullable String name) {
		return name != null && pattern.matcher(name).matches();
	}

	@Override
	public String toString() {
		return text;
	}
}
