package me.whereareiam.yui.feeds.source.github.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * What a review of a pull request on GitHub says.
 */
@Getter
@RequiredArgsConstructor
public enum GitHubReviewState {
	APPROVED("approved"),
	CHANGES_REQUESTED("changes_requested"),
	COMMENTED("commented"),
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
	public static @NotNull GitHubReviewState of(@Nullable String key) {
		return Arrays.stream(values()).filter(value -> value != OTHER && value.key.equalsIgnoreCase(key)).findFirst().orElse(OTHER);
	}
}
