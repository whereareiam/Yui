package me.whereareiam.yui.api.message.embed;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The embeds a plugin lets the server choose in its files, as the files stand at each call. Yui checks them as the
 * plugin starts and on every {@code /yui reload}: an embed that names no other, a text that is no message, or a value
 * the plugin never gives is reported with the setting it is in.
 *
 * <pre>{@code
 * @Component
 * @RequiredArgsConstructor
 * public class GreetingEmbeds implements EmbedChoices {
 *     private final ObjectProvider<GreetingSettings> settings;
 *
 *     public List<EmbedChoice> choices() {
 *         return List.of(new EmbedChoice("settings.yml: embeds.hello", settings.getObject().getEmbeds().getHello(), Set.of("member")));
 *     }
 * }
 * }</pre>
 */
public interface EmbedChoices {
	/**
	 * @return each embed the server may choose
	 */
	@NotNull List<EmbedChoice> choices();
}
