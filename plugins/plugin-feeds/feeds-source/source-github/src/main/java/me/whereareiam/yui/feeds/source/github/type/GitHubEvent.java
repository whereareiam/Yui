package me.whereareiam.yui.feeds.source.github.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * GitHub's name of a webhook event, its {@code X-GitHub-Event}, of those Feeds reads.
 */
@Getter
@RequiredArgsConstructor
public enum GitHubEvent {
	RELEASE("release"),
	PUSH("push"),
	STAR("star"),
	FORK("fork"),
	WORKFLOW_RUN("workflow_run"),
	PULL_REQUEST("pull_request"),
	PULL_REQUEST_REVIEW("pull_request_review"),
	PULL_REQUEST_REVIEW_COMMENT("pull_request_review_comment"),
	ISSUES("issues"),
	ISSUE_COMMENT("issue_comment"),
	COMMIT_COMMENT("commit_comment"),
	DISCUSSION("discussion"),
	DISCUSSION_COMMENT("discussion_comment"),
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
	public static @NotNull GitHubEvent of(@Nullable String key) {
		return Arrays.stream(values()).filter(value -> value != OTHER && value.key.equalsIgnoreCase(key)).findFirst().orElse(OTHER);
	}
}
