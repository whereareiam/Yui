package me.whereareiam.yui.feeds.source.forgejo.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Forgejo's name of a webhook event, its {@code X-Forgejo-Event}, of those Feeds reads.
 */
@Getter
@RequiredArgsConstructor
public enum ForgejoEvent {
	RELEASE("release"),
	PUSH("push"),
	FORK("fork"),
	ACTION_RUN_FAILURE("action_run_failure"),
	PULL_REQUEST("pull_request"),
	PULL_REQUEST_APPROVED("pull_request_approved"),
	PULL_REQUEST_REJECTED("pull_request_rejected"),
	PULL_REQUEST_COMMENT("pull_request_comment"),
	ISSUES("issues"),
	ISSUE_COMMENT("issue_comment"),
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
	public static @NotNull ForgejoEvent of(@Nullable String key) {
		return Arrays.stream(values()).filter(value -> value != OTHER && value.key.equalsIgnoreCase(key)).findFirst().orElse(OTHER);
	}
}
