package me.whereareiam.yui.common.atlas;

import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.type.DiscordKind;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The kinds Atlas names know: Discord's in Yui, and those running plugins bring.
 */
@Component
public class AtlasKinds {
	private final List<AtlasKind> kinds = new CopyOnWriteArrayList<>(Arrays.asList(DiscordKind.values()));

	/**
	 * Adds a plugin's kind; one whose name another kind has already stops the plugin.
	 */
	public void register(@NotNull AtlasKind kind) {
		if (find(kind.singular()).isPresent() || find(kind.plural()).isPresent())
			throw new IllegalStateException("Atlas already has a kind named " + kind.singular() + " or " + kind.plural());

		kinds.add(kind);
	}

	public void unregister(@NotNull AtlasKind kind) {
		kinds.remove(kind);
	}

	/**
	 * @param key a kind's name, singular or plural
	 * @return the kind
	 */
	public @NotNull Optional<AtlasKind> find(@NotNull String key) {
		return kinds.stream().filter(kind -> kind.singular().equals(key) || kind.plural().equals(key)).findFirst();
	}

	/**
	 * @return every kind now
	 */
	public @NotNull List<AtlasKind> all() {
		return List.copyOf(kinds);
	}
}
