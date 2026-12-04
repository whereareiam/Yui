package me.whereareiam.yui.api.message;

import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;

/**
 * Starts embeds of each kind {@code style/embeds.yml} describes, coloured through {@code style/palette.yml}, with
 * the author and footer texts of {@code messages/<locale>/embeds.yml} in Yui's default locale; an empty text is left
 * out. Each call returns a new builder that reads the style as it stands, also after {@code /reload}.
 *
 * <pre>{@code
 * channel.sendMessageEmbeds(embeds.success()
 *         .setTitle(texts.resolve(MESSAGES.title(), member))
 *         .build()).queue();
 * }</pre>
 */
public interface Embeds {
	/** @return an embed of the main kind, for what Yui shows on its own */
	@NotNull EmbedBuilder primary();

	/** @return an embed of the second kind, for what goes beside a primary one */
	@NotNull EmbedBuilder secondary();

	/** @return an embed that tells something worked */
	@NotNull EmbedBuilder success();

	/** @return an embed that warns */
	@NotNull EmbedBuilder warning();

	/** @return an embed that tells something failed */
	@NotNull EmbedBuilder error();

	/** @return an embed that informs */
	@NotNull EmbedBuilder info();
}
