package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The colours of the posts, each a palette name or a hex value. Sender-headed posts also distinguish pushes
 * and closed issues.
 *
 * <pre>{@code
 * colors:
 *   released: "#3FB950"
 *   merged: "#A371F7"
 *   failed: red
 * }</pre>
 */
@Getter
public class PostColors {
	private static final StyleColor PUSH = StyleColor.hex("#2F81F7");
	private static final StyleColor CLOSED_ISSUE = StyleColor.hex("#8250DF");
	private static final StyleColor RELEASED = StyleColor.hex("#3FB950");
	private static final StyleColor MERGED = StyleColor.hex("#A371F7");
	private static final StyleColor FAILED = StyleColor.hex("#F85149");

	private final @NotNull StyleColor push;
	private final @NotNull StyleColor closedIssue;

	/**
	 * A release or a pre-release.
	 */
	private final @NotNull StyleColor released;
	/**
	 * A merged pull request.
	 */
	private final @NotNull StyleColor merged;
	/**
	 * A failed workflow.
	 */
	private final @NotNull StyleColor failed;
	/**
	 * Every other post, and a digest; null for none, so that Discord draws its own grey.
	 */
	private final @Nullable StyleColor other;

	public PostColors() {
		this(null, null, null, null, null, null);
	}

	@JsonCreator
	public PostColors(
			@JsonProperty("push") @Nullable StyleColor push,
			@JsonProperty("closed-issue") @Nullable StyleColor closedIssue,
			@JsonProperty("released") @Nullable StyleColor released,
			@JsonProperty("merged") @Nullable StyleColor merged,
			@JsonProperty("failed") @Nullable StyleColor failed,
			@JsonProperty("other") @Nullable StyleColor other
	) {
		this.push = push == null ? PUSH : push;
		this.closedIssue = closedIssue == null ? CLOSED_ISSUE : closedIssue;
		this.released = released == null ? RELEASED : released;
		this.merged = merged == null ? MERGED : merged;
		this.failed = failed == null ? FAILED : failed;
		this.other = other;
	}
}
