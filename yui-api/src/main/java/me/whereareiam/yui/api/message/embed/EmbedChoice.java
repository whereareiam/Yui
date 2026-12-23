package me.whereareiam.yui.api.message.embed;

import lombok.Value;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * One embed a plugin lets the server choose, as its file stands.
 */
@Value
public class EmbedChoice {
	/**
	 * The file and the setting it is in, such as {@code settings.yml: embeds.hello}.
	 */
	@NotNull String setting;

	@NotNull Embed embed;

	/**
	 * The names of the values the plugin gives it.
	 */
	@NotNull Set<String> values;
}
