package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.feeds.model.FeedSettings;
import me.whereareiam.yui.feeds.model.PostColors;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * Starts the embeds of Feeds' posts in the colours of {@code settings.yml}, read as they stand at each post. A post is
 * the service's, not Yui's, so it carries nothing of Yui's own embed style.
 */
@Component
@RequiredArgsConstructor
public class PostEmbeds {
	private final @NotNull ObjectProvider<FeedSettings> settings;
	private final @NotNull ObjectProvider<Palette> palette;

	/**
	 * @param color which of the colours the post has
	 * @return an empty embed in that colour, or without one when it is null
	 * @throws IllegalArgumentException when the colour names one the palette does not have
	 */
	public @NotNull EmbedBuilder start(@NotNull Function<PostColors, @Nullable StyleColor> color) {
		EmbedBuilder embed = new EmbedBuilder();
		StyleColor chosen = color.apply(settings.getObject().getColors());
		if (chosen != null) embed.setColor(palette.getObject().resolve(chosen));

		return embed;
	}
}
