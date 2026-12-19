package me.whereareiam.yui.api.message.embed;

import me.whereareiam.yui.api.model.config.style.embed.Embed;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * A plugin's own embeds, as {@code style/embeds.yml} has them unless the file changes them. Names are bare; they are
 * used with the plugin's id ({@code feeds:issue}), also in the file and in an embed's {@code extends}. They go with the
 * plugin when it stops.
 *
 * <pre>{@code
 * @Component
 * public class FeedEmbeds implements EmbedDefaults {
 *     public Map<String, Embed> embeds() {
 *         Embed star = new Embed();
 *         star.setTitle("[{project}] New star added");
 *         return Map.of("star", star);
 *     }
 * }
 * }</pre>
 */
public interface EmbedDefaults {
	/**
	 * @return the embeds by bare name; an {@code extends} inside names an embed in full, such as {@code feeds:issue}
	 */
	@NotNull Map<String, Embed> embeds();
}
