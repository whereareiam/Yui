package me.whereareiam.yui.feeds.source.github.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code plugins/feeds-github/settings.yml}: the webhook secret of the GitHub App, best named as an environment
 * variable. Without one every webhook is refused.
 *
 * <pre>{@code
 * secret: "${GITHUB_WEBHOOK_SECRET}"
 * }</pre>
 */
@Getter
public class GitHubSettings {
	private final @NotNull String secret;

	public GitHubSettings() {
		this(null);
	}

	@JsonCreator
	public GitHubSettings(@JsonProperty("secret") @Nullable String secret) {
		this.secret = secret == null ? "" : secret;
	}
}
