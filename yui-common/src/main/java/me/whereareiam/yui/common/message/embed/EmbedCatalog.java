package me.whereareiam.yui.common.message.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.api.style.embed.model.config.EmbedStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * The embeds by name: those of {@code style/embeds.yml}, as the file stands at each call, over the embeds running plugins
 * ship under their id ({@code feeds:issue}), slot by slot. {@link #complete} fills what an embed leaves unset from the
 * embeds its {@code extends} names, one after the other.
 */
@Component
@RequiredArgsConstructor
public class EmbedCatalog {
	/**
	 * Yui's own kinds, which every message is made of in the end.
	 */
	public static final List<String> KINDS = List.of("primary", "secondary", "success", "warning", "error", "info");

	private final @NotNull ObjectProvider<EmbedStyle> style;
	// The embeds each running plugin ships, by its id, under their full names.
	private final Map<String, Map<String, Embed>> plugins = new ConcurrentHashMap<>();

	/**
	 * @param plugin a starting plugin's id
	 * @param embeds its embeds by bare name
	 */
	void add(@NotNull String plugin, @NotNull Map<String, Embed> embeds) {
		Map<String, Embed> named = new LinkedHashMap<>();
		embeds.forEach((name, embed) -> named.put(plugin + ":" + name, embed));
		plugins.put(plugin, Map.copyOf(named));
	}

	/**
	 * @param plugin a stopping plugin's id
	 */
	void remove(@NotNull String plugin) {
		plugins.remove(plugin);
	}

	/**
	 * @param name a name, such as {@code feeds:issue}
	 * @return whether it is a running plugin's, or Yui's or the file's own, rather than of a plugin that is not running
	 */
	boolean present(@NotNull String name) {
		int colon = name.indexOf(':');
		return colon < 0 || plugins.containsKey(name.substring(0, colon));
	}

	/**
	 * @return the name of every embed, the file's and the running plugins'
	 */
	public @NotNull Set<String> names() {
		Set<String> names = new LinkedHashSet<>(style.getObject().all().keySet());
		plugins.values().forEach(embeds -> names.addAll(embeds.keySet()));

		return names;
	}

	/**
	 * @param name an embed's name
	 * @return the embed: the file's over the plugin's of that name, as written, without what it {@code extends}
	 */
	@NotNull Optional<Embed> named(@NotNull String name) {
		Embed written = style.getObject().get(name).orElse(null);
		Embed shipped = shipped(name);
		if (written == null || shipped == null) return Optional.ofNullable(written == null ? shipped : written);

		return Optional.of(EmbedSlots.over(written, shipped, true));
	}

	/**
	 * @param embed an embed
	 * @return the embed with every slot it leaves unset filled from the embeds its {@code extends} names
	 * @throws IllegalArgumentException when an {@code extends} names no embed, or the embeds name each other in a circle
	 */
	@NotNull Embed complete(@NotNull Embed embed) {
		return complete(embed, name -> false);
	}

	/**
	 * @param embed an embed a server chose for a message
	 * @return the embed as {@link #complete} gives it, without what Yui's own {@link #KINDS kinds} add: what the server
	 * wants in place of what the message shows by itself
	 */
	@NotNull Embed written(@NotNull Embed embed) {
		return complete(embed, KINDS::contains);
	}

	private Embed complete(Embed embed, Predicate<String> end) {
		Set<String> seen = new LinkedHashSet<>();
		Embed completed = embed;
		String base = embed.getBase();
		while (base != null && !end.test(base)) {
			if (!seen.add(base))
				throw new IllegalArgumentException("its extends go round in a circle: " + String.join(" → ", seen) + " → " + base);

			Embed next = named(base).orElseThrow(() -> new IllegalArgumentException(missing(seen)));
			completed = EmbedSlots.over(completed, next, false);
			base = next.getBase();
		}

		return completed;
	}

	private @Nullable Embed shipped(String name) {
		return plugins.values().stream()
				.map(embeds -> embeds.get(name))
				.filter(Objects::nonNull)
				.findFirst()
				.orElse(null);
	}

	private static String missing(Set<String> seen) {
		String last = seen.stream().reduce((first, second) -> second).orElseThrow();

		return "it extends " + last + ", which is no embed";
	}
}
