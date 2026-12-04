package me.whereareiam.yui.api.util.style;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.EmbedMessages;
import me.whereareiam.yui.api.message.GeneratedEmbedMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import net.dv8tion.jda.api.EmbedBuilder;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Embeds of each kind in {@code style/embeds.yml}, coloured through the palette, with the author and footer texts
 * of {@code messages/<locale>/embeds.yml}, in Yui's default locale; an empty one is left out. Each call returns a new
 * builder.
 * A kind whose colour names no palette colour is refused when the embeds are built, so Yui does not start with it.
 */
public class Embeds {
	private static final EmbedMessages MESSAGES = new GeneratedEmbedMessages();

	private final Palette palette;
	private final EmbedStyle embedStyle;
	private final TextService texts;

	public Embeds(Palette palette, EmbedStyle embedStyle, TextService texts) {
		this.palette = Objects.requireNonNull(palette, "palette must not be null");
		this.embedStyle = Objects.requireNonNull(embedStyle, "embedStyle must not be null");
		this.texts = Objects.requireNonNull(texts, "texts must not be null");

		kinds().forEach(this::check);
	}

	public EmbedBuilder primary() {
		return build(embedStyle.getPrimary(), MESSAGES.primary().author(), MESSAGES.primary().footer());
	}

	public EmbedBuilder secondary() {
		return build(embedStyle.getSecondary(), MESSAGES.secondary().author(), MESSAGES.secondary().footer());
	}

	public EmbedBuilder success() {
		return build(embedStyle.getSuccess(), MESSAGES.success().author(), MESSAGES.success().footer());
	}

	public EmbedBuilder warning() {
		return build(embedStyle.getWarning(), MESSAGES.warning().author(), MESSAGES.warning().footer());
	}

	public EmbedBuilder error() {
		return build(embedStyle.getError(), MESSAGES.error().author(), MESSAGES.error().footer());
	}

	public EmbedBuilder info() {
		return build(embedStyle.getInfo(), MESSAGES.info().author(), MESSAGES.info().footer());
	}

	private EmbedBuilder build(Embed embed, Message author, Message footer) {
		EmbedBuilder builder = new EmbedBuilder();
		if (embed == null) return builder;

		author(builder, texts.resolve(author), embed.getAuthor());
		footer(builder, texts.resolve(footer), embed.getFooter());
		if (present(embed.getLink())) builder.setUrl(embed.getLink());
		if (present(embed.getThumbnail())) builder.setThumbnail(embed.getThumbnail());
		if (present(embed.getImage())) builder.setImage(embed.getImage());
		if (embed.isTimestamp()) builder.setTimestamp(Instant.now());
		if (embed.getColor() != null) builder.setColor(palette.resolve(embed.getColor()));

		return builder;
	}

	private Map<String, Embed> kinds() {
		Map<String, Embed> kinds = new LinkedHashMap<>();
		kinds.put("primary", embedStyle.getPrimary());
		kinds.put("secondary", embedStyle.getSecondary());
		kinds.put("success", embedStyle.getSuccess());
		kinds.put("warning", embedStyle.getWarning());
		kinds.put("error", embedStyle.getError());
		kinds.put("info", embedStyle.getInfo());

		return kinds;
	}

	private void check(String kind, Embed embed) {
		if (!(embed != null && embed.getColor() instanceof StyleColor.Named named)) return;

		if (palette.get(named.name()).isEmpty())
			throw new IllegalStateException("style/embeds.yml: " + kind + ".color names no colour '" + named.name()
					+ "' in style/palette.yml");
	}

	private static void author(EmbedBuilder builder, String name, Embed.Author author) {
		if (!present(name)) return;

		builder.setAuthor(name, author == null ? null : author.getUrl(), author == null ? null : author.getIcon());
	}

	private static void footer(EmbedBuilder builder, String text, Embed.Footer footer) {
		if (!present(text)) return;

		builder.setFooter(text, footer == null ? null : footer.getIcon());
	}

	private static boolean present(String text) {
		return text != null && !text.isBlank();
	}
}
