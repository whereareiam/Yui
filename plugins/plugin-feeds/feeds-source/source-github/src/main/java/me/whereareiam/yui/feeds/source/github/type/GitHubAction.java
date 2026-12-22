package me.whereareiam.yui.feeds.source.github.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * What a GitHub webhook says happened, its {@code action}, of those Feeds reads.
 */
@Getter
@RequiredArgsConstructor
public enum GitHubAction {
	PUBLISHED("published"),
	CREATED("created"),
	OPENED("opened"),
	REOPENED("reopened"),
	CLOSED("closed"),
	SUBMITTED("submitted"),
	ANSWERED("answered"),
	COMPLETED("completed"),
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
	public static @NotNull GitHubAction of(@Nullable String key) {
		return Arrays.stream(values()).filter(value -> value != OTHER && value.key.equalsIgnoreCase(key)).findFirst().orElse(OTHER);
	}
}
