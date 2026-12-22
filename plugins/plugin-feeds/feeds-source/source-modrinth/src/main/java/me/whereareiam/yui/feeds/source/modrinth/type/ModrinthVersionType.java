package me.whereareiam.yui.feeds.source.modrinth.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * How ready a version on Modrinth is: a {@code release}, or a {@code beta} or {@code alpha}, which Feeds posts as pre-released.
 */
@Getter
@RequiredArgsConstructor
public enum ModrinthVersionType {
	RELEASE("release"),
	BETA("beta"),
	ALPHA("alpha"),
	/**
	 * Any other, which Feeds posts as pre-released.
	 */
	OTHER("");

	/**
	 * How the service writes it.
	 */
	private final @NotNull String key;

	/**
	 * @param key how the service writes it, or null when it wrote none
	 * @return the one it names, {@link #OTHER} for any other
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull ModrinthVersionType of(@Nullable String key) {
		return Arrays.stream(values()).filter(value -> value != OTHER && value.key.equalsIgnoreCase(key)).findFirst().orElse(OTHER);
	}
}
