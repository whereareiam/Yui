package me.whereareiam.yui.common.message.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.ChosenEmbed;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.api.style.model.config.Palette;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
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
		return fill(embed, new Reading(values, null));
	}

	/**
	 * @param embed   the embed a server chose for a message, with nothing left to take from what it extends
	 * @param written the slots of it the server wants in place of the message's own
	 * @param chosen  the message
	 * @return the embed filled in, with the message's own in every slot {@code written} leaves unset
	 */
	@NotNull EmbedBuilder fill(@NotNull Embed embed, @NotNull Embed written, @NotNull ChosenEmbed chosen) {
		Reading reading = new Reading(chosen.getValues(), chosen.getLanguage());
		EmbedBuilder builder = fill(embed, reading);
		if (chosen.getOwn() != null) own(builder, written, chosen.getOwn(), reading);

		return builder;
	}

	private void own(EmbedBuilder builder, Embed written, MessageEmbed own, Reading reading) {
		if (written.getTitle() == null && own.getTitle() != null)
			builder.setTitle(own.getTitle(), written.getLink() == null ? own.getUrl() : address(written.getLink(), reading));
		if (written.getDescription() == null && own.getDescription() != null) builder.setDescription(own.getDescription());
		if (written.getFields() == null && !own.getFields().isEmpty()) {
			builder.clearFields();
			own.getFields().forEach(builder::addField);
		}

		if (written.getThumbnail() == null && own.getThumbnail() != null) builder.setThumbnail(own.getThumbnail().getUrl());
		if (written.getImage() == null && own.getImage() != null) builder.setImage(own.getImage().getUrl());
		if (written.getTimestamp() == null && own.getTimestamp() != null) builder.setTimestamp(own.getTimestamp());
	}

	private EmbedBuilder fill(Embed embed, Reading reading) {
		EmbedBuilder builder = new EmbedBuilder();
		if (embed.getColor() != null) builder.setColor(palette.getObject().resolve(embed.getColor()));
		if (Boolean.TRUE.equals(embed.getTimestamp())) builder.setTimestamp(Instant.now());

		author(builder, embed.getAuthor(), reading);
		String title = text(embed.getTitle(), reading);
		if (!title.isBlank()) builder.setTitle(shorten(title, MessageEmbed.TITLE_MAX_LENGTH), address(embed.getLink(), reading));

		String description = text(embed.getDescription(), reading);
		if (!description.isBlank()) builder.setDescription(shorten(description, MessageEmbed.DESCRIPTION_MAX_LENGTH));

		fields(builder, embed, reading);
		builder.setThumbnail(address(embed.getThumbnail(), reading));
		builder.setImage(address(embed.getImage(), reading));
		footer(builder, embed.getFooter(), reading);

		return builder;
	}

	private void author(EmbedBuilder builder, Embed.@Nullable Author author, Reading reading) {
		if (author == null) return;

		String name = plain(author.getName(), reading);
		if (name.isBlank()) return;

		String url = address(author.getUrl(), reading);
		builder.setAuthor(shorten(name, MessageEmbed.AUTHOR_MAX_LENGTH), url, address(author.getIcon(), reading));
	}

	private void fields(EmbedBuilder builder, Embed embed, Reading reading) {
		if (embed.getFields() == null) return;

		for (Embed.Field field : embed.getFields()) {
			String name = text(field.getName(), reading);
			String value = text(field.getValue(), reading);
			if (name.isBlank() && value.isBlank()) continue;

			builder.addField(shorten(name.isBlank() ? BLANK : name, MessageEmbed.TITLE_MAX_LENGTH),
					shorten(value.isBlank() ? BLANK : value, MessageEmbed.VALUE_MAX_LENGTH), field.isInline());
		}
	}

	private void footer(EmbedBuilder builder, Embed.@Nullable Footer footer, Reading reading) {
		if (footer == null) return;

		String text = plain(footer.getText(), reading);
		if (!text.isBlank()) builder.setFooter(shorten(text, MessageEmbed.TEXT_MAX_LENGTH), address(footer.getIcon(), reading));
	}

	private String text(@Nullable String written, Reading reading) {
		return written == null ? "" : reading.text(texts, Content.of(written)).strip();
	}

	private String plain(@Nullable String written, Reading reading) {
		return written == null ? "" : reading.plain(texts, Content.of(written)).strip();
	}

	// An address Discord takes: a web address, or none when the text is empty or none.
	private @Nullable String address(@Nullable String written, Reading reading) {
		String address = plain(written, reading);

		return address.startsWith("https://") || address.startsWith("http://") ? address : null;
	}

	private static String shorten(String text, int max) {
		return text.length() <= max ? text : text.substring(0, max - 1) + "…";
	}

	/**
	 * How one embed's texts are read: with its values, in one language or, without one, in Yui's default locale.
	 */
	private record Reading(@NotNull Map<String, ? extends Value> values, @Nullable DiscordLocale language) {
		String text(TextService texts, Content content) {
			return language == null ? texts.resolve(content, values) : texts.resolve(content, values, language);
		}

		String plain(TextService texts, Content content) {
			return language == null ? texts.plain(content, values) : texts.plain(content, values, language);
		}
	}
}
