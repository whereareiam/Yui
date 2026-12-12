package me.whereareiam.yui.common.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.message.EmbedMessages;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.GeneratedEmbedMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * The embeds of {@code style/embeds.yml}, read as the style stands at each call. A kind whose colour names no colour
 * of the palette is refused when Yui starts and on every reload, so Yui never runs with it.
 */
@Component
public class ConfiguredEmbeds implements Embeds, Reloadable {
	private static final EmbedMessages MESSAGES = new GeneratedEmbedMessages();

	private final ObjectProvider<Palette> palette;
	private final ObjectProvider<EmbedStyle> style;
	private final TextService texts;

	public ConfiguredEmbeds(
			@NotNull ObjectProvider<Palette> palette,
			@NotNull ObjectProvider<EmbedStyle> style,
			@NotNull TextService texts,
			@NotNull Registry<Reloadable> reloadables
	) {
		this.palette = palette;
		this.style = style;
		this.texts = texts;

		reload();
		reloadables.register(this);
	}

	@Override
	public void reload() {
		EmbedStyle current = style.getObject();

		check("primary", current.getPrimary());
		check("secondary", current.getSecondary());
		check("success", current.getSuccess());
		check("warning", current.getWarning());
		check("error", current.getError());
		check("info", current.getInfo());
	}

	@Override
	public @NotNull EmbedBuilder primary() {
		return build(style.getObject().getPrimary(), MESSAGES.primary().author(), MESSAGES.primary().footer());
	}

	@Override
	public @NotNull EmbedBuilder secondary() {
		return build(style.getObject().getSecondary(), MESSAGES.secondary().author(), MESSAGES.secondary().footer());
	}

	@Override
	public @NotNull EmbedBuilder success() {
		return build(style.getObject().getSuccess(), MESSAGES.success().author(), MESSAGES.success().footer());
	}

	@Override
	public @NotNull EmbedBuilder warning() {
		return build(style.getObject().getWarning(), MESSAGES.warning().author(), MESSAGES.warning().footer());
	}

	@Override
	public @NotNull EmbedBuilder error() {
		return build(style.getObject().getError(), MESSAGES.error().author(), MESSAGES.error().footer());
	}

	@Override
	public @NotNull EmbedBuilder info() {
		return build(style.getObject().getInfo(), MESSAGES.info().author(), MESSAGES.info().footer());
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
		if (embed.getColor() != null) builder.setColor(palette.getObject().resolve(embed.getColor()));

		return builder;
	}

	/** Refuses the embed written under {@code field} when its colour names no colour of the palette. */
	private void check(String field, Embed embed) {
		if (!(embed != null && embed.getColor() instanceof StyleColor.Named named)) return;

		if (palette.getObject().get(named.name()).isEmpty())
			throw new IllegalStateException("style/embeds.yml: " + field + ".color names no colour '" + named.name()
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
