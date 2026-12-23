package me.whereareiam.yui.api.message.embed;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A message whose embed the server chooses in a file: the embed it chose, by name or written in place, and what the
 * code shows by itself. What the chosen embed sets, itself or through an embed of the server's own it extends, wins;
 * where it leaves a slot unset the code's {@code own} is shown, and below both the kind it is made of ({@code primary},
 * {@code info}, ...) gives its colour, author and footer.
 *
 * <pre>{@code
 * embeds.of(ChosenEmbed.builder()
 *         .embed(settings.getEmbeds().getEnd())
 *         .value("member", Value.text(member.getAsMention()))
 *         .own(new EmbedBuilder().setTitle(texts.resolve(MESSAGES.end().title(), member)).build())
 *         .language(member.getPrimaryLanguage())
 *         .build());
 * }</pre>
 */
@Value
@Builder
public class ChosenEmbed {
	/**
	 * The embed the server chose.
	 */
	@NotNull Embed embed;

	/**
	 * The values its texts insert, by name; the plugin names them in its {@link EmbedChoices}.
	 */
	@Singular
	@NotNull Map<String, me.whereareiam.semantica.Value> values;

	/**
	 * What the code shows where the chosen embed leaves a slot unset; null for nothing.
	 */
	@Nullable MessageEmbed own;

	/**
	 * The language of the texts it references; null for Yui's default locale.
	 */
	@Nullable DiscordLocale language;
}
