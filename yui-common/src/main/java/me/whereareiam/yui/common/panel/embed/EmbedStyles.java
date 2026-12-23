package me.whereareiam.yui.common.panel.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.common.message.embed.EmbedCatalog;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.selections.SelectMenu;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The embeds of {@code style/embeds.yml} a message of {@code /embed} may be drawn with: Yui's own kinds, then the
 * file's own. A plugin's, and one that inserts values, are left out, since {@code /embed} has none to give.
 */
@Component
@RequiredArgsConstructor
public class EmbedStyles {
	// A message of Discord's has no alpha in its colour, and one Yui builds has.
	private static final int RGB = 0xFFFFFF;

	private final @NotNull EmbedCatalog catalog;
	private final @NotNull Embeds embeds;

	/**
	 * @return their names, as many as a menu holds
	 */
	public @NotNull List<String> names() {
		Stream<String> own = catalog.names().stream()
				.filter(name -> name.indexOf(':') < 0 && !EmbedCatalog.KINDS.contains(name))
				.filter(name -> embeds.faults(Embed.of(name), value -> false).isEmpty());

		return Stream.concat(EmbedCatalog.KINDS.stream(), own).limit(SelectMenu.OPTIONS_MAX_AMOUNT).toList();
	}

	/**
	 * @param name one of the {@link #names()}
	 * @return a new embed in this style
	 */
	public @NotNull EmbedBuilder embed(@NotNull String name) {
		return embeds.of(name, Map.of());
	}

	/**
	 * @param color a message's colour
	 * @return the first style of that colour, to edit the message in
	 */
	public @NotNull Optional<String> colored(int color) {
		return names().stream().filter(name -> (embed(name).setDescription(name).build().getColorRaw() & RGB) == (color & RGB)).findFirst();
	}
}
