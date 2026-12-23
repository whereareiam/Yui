package me.whereareiam.yui.api.style.embed.model.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import me.whereareiam.yui.api.style.model.config.StyleColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One embed of {@code style/embeds.yml}, or one a plugin's file writes in place: its colour, author, title and link,
 * description, fields, thumbnail, image, footer and timestamp. Every text and address is written in the message syntax,
 * so it holds the values the code gives it ({@code {sender}}, {@code {project.url}}) and references to translated texts
 * ({@code {@embeds.primary.footer}}). A text that comes out empty is left out of the embed.
 *
 * <p>Wherever a file takes an embed it also takes the name of one, {@code my-issue}, which is that embed unchanged, as
 * {@code { extends: my-issue }} is.</p>
 *
 * <p>A slot left unset takes the value of the embed {@code extends} names, and an embed of the same name a plugin
 * ships is completed the same way, so a file changes what it writes and keeps the rest.</p>
 *
 * <pre>{@code
 * issue:
 *   color: "#EB6420"
 *   author: { name: "{sender}", url: "{sender.url}", icon: "{sender.avatar}" }
 *   title: "Issue opened: {subject}"
 *   link: "{url}"
 *   description: "{excerpt}"
 *   footer: { text: "{project}" }
 * issue-closed:
 *   extends: issue
 *   color: "#000000"
 * }</pre>
 */
@Getter
@Setter
@NoArgsConstructor
public class Embed {
	/**
	 * The embed whose slots this one takes where it leaves its own unset; null for none.
	 */
	@JsonProperty("extends")
	private @Nullable String base;
	private @Nullable StyleColor color;
	private @Nullable Author author;
	private @Nullable String title;
	/**
	 * The address the title links.
	 */
	private @Nullable String link;
	private @Nullable String description;
	/**
	 * Its fields, in order; unset takes the base's, and an empty list has none.
	 */
	private @Nullable List<Field> fields;
	/**
	 * The address of the small picture at its right.
	 */
	private @Nullable String thumbnail;
	/**
	 * The address of the picture below it.
	 */
	private @Nullable String image;
	private @Nullable Footer footer;
	/**
	 * Whether it carries the time it is sent.
	 */
	private @Nullable Boolean timestamp;

	/**
	 * @param base the name of an embed
	 * @return an embed that is that one, unchanged
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull Embed of(@NotNull String base) {
		Embed embed = new Embed();
		embed.setBase(base);

		return embed;
	}

	/**
	 * The line above the title: its text, the address it links and its icon's address.
	 */
	@Getter
	@Setter
	public static class Author {
		private @Nullable String name;
		private @Nullable String url;
		private @Nullable String icon;
	}

	/**
	 * The line below the embed: its text and its icon's address.
	 */
	@Getter
	@Setter
	public static class Footer {
		private @Nullable String text;
		private @Nullable String icon;
	}

	/**
	 * A field: its name above its value, beside the fields around it when it is inline.
	 */
	@Getter
	@Setter
	public static class Field {
		private @Nullable String name;
		private @Nullable String value;
		private boolean inline;
	}
}
