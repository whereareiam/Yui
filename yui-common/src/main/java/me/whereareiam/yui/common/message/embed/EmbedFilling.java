package me.whereareiam.yui.common.message.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.api.style.model.config.Palette;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

/**
 * Fills in a completed embed with the values its texts insert: the title, description and fields as text for Discord,
 * whose values are shown as written; the author's and footer's lines, which Discord shows without markdown, and the
 * addresses as plain text. A text that comes out empty is left out, an address that is no web address too, and a text
 * longer than Discord takes is cut with {@code …}.
 */
@Component
@RequiredArgsConstructor
public class EmbedFilling {
	// What an empty name or value of a field shows, since Discord takes no field without both.
	private static final String BLANK = "​";

	private final @NotNull TextService texts;
	private final @NotNull ObjectProvider<Palette> palette;

	/**
	 * @param embed  an embed with nothing left to take from what it extends
	 * @param values the values its texts insert
	 * @return the embed filled in
	 */
	@NotNull EmbedBuilder fill(@NotNull Embed embed, @NotNull Map<String, ? extends Value> values) {
		EmbedBuilder builder = new EmbedBuilder();
		if (embed.getColor() != null) builder.setColor(palette.getObject().resolve(embed.getColor()));
		if (Boolean.TRUE.equals(embed.getTimestamp())) builder.setTimestamp(Instant.now());

		author(builder, embed.getAuthor(), values);
		String title = text(embed.getTitle(), values);
		if (!title.isBlank()) builder.setTitle(shorten(title, MessageEmbed.TITLE_MAX_LENGTH), address(embed.getLink(), values));

		String description = text(embed.getDescription(), values);
		if (!description.isBlank()) builder.setDescription(shorten(description, MessageEmbed.DESCRIPTION_MAX_LENGTH));

		fields(builder, embed, values);
		builder.setThumbnail(address(embed.getThumbnail(), values));
		builder.setImage(address(embed.getImage(), values));
		footer(builder, embed.getFooter(), values);

		return builder;
	}

	private void author(EmbedBuilder builder, Embed.@Nullable Author author, Map<String, ? extends Value> values) {
		if (author == null) return;

		String name = plain(author.getName(), values);
		if (name.isBlank()) return;

		String url = address(author.getUrl(), values);
		builder.setAuthor(shorten(name, MessageEmbed.AUTHOR_MAX_LENGTH), url, address(author.getIcon(), values));
	}

	private void fields(EmbedBuilder builder, Embed embed, Map<String, ? extends Value> values) {
		if (embed.getFields() == null) return;

		for (Embed.Field field : embed.getFields()) {
			String name = text(field.getName(), values);
			String value = text(field.getValue(), values);
			if (name.isBlank() && value.isBlank()) continue;

			builder.addField(shorten(name.isBlank() ? BLANK : name, MessageEmbed.TITLE_MAX_LENGTH),
					shorten(value.isBlank() ? BLANK : value, MessageEmbed.VALUE_MAX_LENGTH), field.isInline());
		}
	}

	private void footer(EmbedBuilder builder, Embed.@Nullable Footer footer, Map<String, ? extends Value> values) {
		if (footer == null) return;

		String text = plain(footer.getText(), values);
		if (!text.isBlank()) builder.setFooter(shorten(text, MessageEmbed.TEXT_MAX_LENGTH), address(footer.getIcon(), values));
	}

	private String text(@Nullable String written, Map<String, ? extends Value> values) {
		return written == null ? "" : texts.resolve(Content.of(written), values).strip();
	}

	private String plain(@Nullable String written, Map<String, ? extends Value> values) {
		return written == null ? "" : texts.plain(Content.of(written), values).strip();
	}

	// An address Discord takes: a web address, or none when the text is empty or none.
	private @Nullable String address(@Nullable String written, Map<String, ? extends Value> values) {
		String address = plain(written, values);

		return address.startsWith("https://") || address.startsWith("http://") ? address : null;
	}

	private static String shorten(String text, int max) {
		return text.length() <= max ? text : text.substring(0, max - 1) + "…";
	}
}
