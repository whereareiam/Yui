package me.whereareiam.yui.api.panel;

import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Content its owner draws: the embeds of a live panel, such as a voice room's settings or a ticket's state, asked for
 * each time Yui draws the panel, when it is kept, on {@link PanelService#redraw} and after a restart. Yui edits the
 * message only when what it draws changed.
 *
 * <pre>{@code
 * PanelDrawing drawing = () -> List.of(embeds.info()
 *         .setTitle(room.getName())
 *         .addField(texts.resolve(MESSAGES.limit()), String.valueOf(room.getLimit()), true)
 *         .build());
 * }</pre>
 */
@FunctionalInterface
public non-sealed interface PanelDrawing extends PanelContent {
	/**
	 * How many embeds a message holds, Discord's limit.
	 */
	int MAX_EMBEDS = 10;

	/**
	 * @return the embeds the panel shows now, one to {@value #MAX_EMBEDS}; none leaves the panel unposted
	 */
	@NotNull List<MessageEmbed> draw();
}
