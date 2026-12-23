package me.whereareiam.yui.api.panel;

import lombok.Builder;
import lombok.Value;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fixed texts of a panel: a title, a description and an image's link, each a text in every language Yui has. The panel
 * shows them in the server's language, and {@link #isTranslate()} adds the button of Yui's action {@code translate},
 * which shows them to a member in theirs. A text that is missing or that the installation has not written is left out;
 * a panel needs a title or a description to be posted.
 *
 * <pre>{@code
 * PanelTexts.builder()
 *         .title(MESSAGES.rules().title())
 *         .description(MESSAGES.rules().description())
 *         .style(Embed.of("info"))
 *         .translate(true)
 *         .build();
 * }</pre>
 */
@Value
@Builder
public class PanelTexts implements PanelContent {
	@Nullable Message title;

	@Nullable Message description;

	/**
	 * The link of an image shown under the text, as a text, so a language may show its own.
	 */
	@Nullable Message image;

	/**
	 * The embed it is drawn with, one of {@code style/embeds.yml} by name or one written in place. What it sets itself is
	 * shown in place of these texts.
	 */
	@Builder.Default
	@NotNull Embed style = Embed.of("primary");

	/**
	 * Whether it carries the button that shows its texts to a member in their own language, after its other controls.
	 */
	boolean translate;
}
