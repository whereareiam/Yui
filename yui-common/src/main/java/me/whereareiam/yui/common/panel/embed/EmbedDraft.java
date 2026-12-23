package me.whereareiam.yui.common.panel.embed;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.panel.type.PanelStyle;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * What {@code /embed} asks for, page by page: the title, the text, the style and an image, and where the embed goes,
 * a new message in a channel or a message of Yui's to edit.
 */
@Getter
@Setter
@RequiredArgsConstructor
public class EmbedDraft {
	private static final Pattern LINK = Pattern.compile("https?://\\S+");

	private final long channel;

	/**
	 * The message it edits; 0 for a new one.
	 */
	private final long message;

	private @Nullable String title;
	private @Nullable String text;
	private @NotNull PanelStyle style = PanelStyle.PRIMARY;
	private @Nullable String image;

	/**
	 * @return whether it edits a message rather than posting one
	 */
	public boolean editing() {
		return message != 0;
	}

	/**
	 * @return whether its image is blank or a link
	 */
	public boolean imageValid() {
		return image == null || image.isBlank() || LINK.matcher(image).matches();
	}

	/**
	 * @param embeds Yui's embeds, for the style
	 * @return the embed it makes
	 */
	public @NotNull MessageEmbed embed(@NotNull Embeds embeds) {
		EmbedBuilder embed = style.embed(embeds);
		if (title != null && !title.isBlank()) embed.setTitle(title);
		if (text != null && !text.isBlank()) embed.setDescription(text);
		if (image != null && !image.isBlank() && imageValid()) embed.setImage(image);

		return embed.build();
	}
}
