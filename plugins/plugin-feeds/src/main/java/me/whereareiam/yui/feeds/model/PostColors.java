package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The colours of the posts, each a palette name or a hex value. Only an outcome has a colour of its own, so that the
 * posts it marks stand out of the others; every other post has {@link #other}.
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
	private static final StyleColor RELEASED = StyleColor.hex("#3FB950");
	private static final StyleColor MERGED = StyleColor.hex("#A371F7");
	private static final StyleColor FAILED = StyleColor.hex("#F85149");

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
		this(null, null, null, null);
	}

	@JsonCreator
	public PostColors(
			@JsonProperty("released") @Nullable StyleColor released,
			@JsonProperty("merged") @Nullable StyleColor merged,
			@JsonProperty("failed") @Nullable StyleColor failed,
			@JsonProperty("other") @Nullable StyleColor other
	) {
		this.released = released == null ? RELEASED : released;
		this.merged = merged == null ? MERGED : merged;
		this.failed = failed == null ? FAILED : failed;
		this.other = other;
	}
}
