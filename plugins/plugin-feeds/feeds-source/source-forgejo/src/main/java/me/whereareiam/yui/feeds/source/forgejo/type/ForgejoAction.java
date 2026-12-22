package me.whereareiam.yui.feeds.source.forgejo.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * What a Forgejo webhook says happened, its {@code action}, of those Feeds reads.
 */
@Getter
@RequiredArgsConstructor
public enum ForgejoAction {
	PUBLISHED("published"),
	OPENED("opened"),
	REOPENED("reopened"),
	CLOSED("closed"),
	REVIEWED("reviewed"),
	CREATED("created"),
	FAILURE("failure"),
	/**
	 * Any other, which Feeds posts nothing of.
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
	public static @NotNull ForgejoAction of(@Nullable String key) {
		return Arrays.stream(values()).filter(value -> value != OTHER && value.key.equalsIgnoreCase(key)).findFirst().orElse(OTHER);
	}
}
