package me.whereareiam.yui.feeds.source.forgejo.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code plugins/feeds-forgejo/settings.yml}: the secret of the webhooks Forgejo sends, best named as an environment
 * variable. Without one every webhook is refused.
 *
 * <pre>{@code
 * secret: "${FORGEJO_WEBHOOK_SECRET}"
 * }</pre>
 */
@Getter
public class ForgejoSettings {
	private final @NotNull String secret;

	public ForgejoSettings() {
		this(null);
	}

	@JsonCreator
	public ForgejoSettings(@JsonProperty("secret") @Nullable String secret) {
		this.secret = secret == null ? "" : secret;
	}
}
