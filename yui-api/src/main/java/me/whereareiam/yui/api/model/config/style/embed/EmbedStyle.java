package me.whereareiam.yui.api.model.config.style.embed;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

/**
 * {@code style/embeds.yml}: how each kind of embed looks. Code asks {@code Embeds} for a kind ({@code embeds.error()})
 * and gets an embed in its colour and decoration.
 *
 * <pre>{@code
 * primary:
 *   color: brand
 *   timestamp: true
 * error:
 *   color: "#E03131"
 * }</pre>
 */
@Getter
@Setter
public class EmbedStyle {
	private @NotNull Embed primary;
	private @NotNull Embed secondary;
	private @NotNull Embed success;
	private @NotNull Embed warning;
	private @NotNull Embed error;
	private @NotNull Embed info;
}
