package me.whereareiam.yui.api.model.config.style.embed;

import me.whereareiam.configura.annotation.PreserveUnknownFields;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * {@code style/embeds.yml}: Yui's embeds by name. Yui's own kinds ({@code primary}, {@code secondary}, {@code success},
 * {@code warning}, {@code error}, {@code info}) are always there; a plugin's embeds are named with its id
 * ({@code feeds:issue}), and the file changes them as it changes Yui's, slot by slot. Any other name is an embed of the
 * file's own, which a plugin's settings may name.
 *
 * <pre>{@code
 * primary:
 *   color: brand
 *   timestamp: true
 * error:
 *   color: "#E03131"
 * "feeds:star":
 *   color: yellow
 * }</pre>
 */
@PreserveUnknownFields
public class EmbedStyle {
	private final @NotNull Map<String, Embed> embeds;

	public EmbedStyle() {
		this(Map.of());
	}

	/**
	 * @param embeds the embeds by name
	 */
	public EmbedStyle(@NotNull Map<String, Embed> embeds) {
		this.embeds = Collections.unmodifiableMap(new LinkedHashMap<>(embeds));
	}

	/**
	 * @return every embed by its name, in the file's order
	 */
	public @NotNull Map<String, Embed> all() {
		return embeds;
	}

	/**
	 * @param name an embed's name
	 * @return the embed, as the file has it
	 */
	public @NotNull Optional<Embed> get(@NotNull String name) {
		return Optional.ofNullable(embeds.get(name));
	}
}
