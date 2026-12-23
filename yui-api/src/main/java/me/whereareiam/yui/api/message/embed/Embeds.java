package me.whereareiam.yui.api.message.embed;

import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Fills in the embeds of {@code style/embeds.yml}, Yui's own kinds and those plugins ship ({@link EmbedDefaults}),
 * coloured through {@code style/palette.yml}, with their texts in Yui's default locale; a text that comes out empty is
 * left out. Each call returns a new builder that reads the style as it stands, also after {@code /reload}.
 *
 * <pre>{@code
 * channel.sendMessageEmbeds(embeds.success()
 *         .setTitle(texts.resolve(MESSAGES.title(), member))
 *         .build()).queue();
 *
 * channel.sendMessageEmbeds(embeds.of("feeds:star", Map.of("project", Value.text("whereareiam/Yui"))).build()).queue();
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

	/**
	 * @param name a name, such as {@code feeds:issue.closed}
	 * @return whether an embed of {@code style/embeds.yml} or of a running plugin has it
	 */
	boolean has(@NotNull String name);

	/**
	 * @param name   an embed's name, such as {@code feeds:star}
	 * @param values the values its texts insert, by name
	 * @return the embed filled in
	 * @throws IllegalArgumentException when no embed has that name
	 */
	@NotNull EmbedBuilder of(@NotNull String name, @NotNull Map<String, ? extends Value> values);

	/**
	 * Fills in an embed a plugin's file writes in place, such as a route's own, which takes what it leaves unset from
	 * the embed its {@code extends} names.
	 *
	 * @param embed  the embed
	 * @param values the values its texts insert, by name
	 * @return the embed filled in
	 * @throws IllegalArgumentException when it has one of the {@link #faults faults} that stop it from being filled in
	 */
	@NotNull EmbedBuilder of(@NotNull Embed embed, @NotNull Map<String, ? extends Value> values);

	/**
	 * Fills in the embed the server chose for a message, over what the code shows by itself.
	 *
	 * @param chosen the embed, its values and the code's own
	 * @return the embed filled in
	 * @throws IllegalArgumentException when it has one of the {@link #faults faults} that stop it from being filled in
	 */
	@NotNull EmbedBuilder of(@NotNull ChosenEmbed chosen);

	/**
	 * @param embed an embed a plugin's file writes, or one of {@code style/embeds.yml} by {@link Embed#of(String)}
	 * @param known whether the code gives a value of that name, such as {@code sender.url}
	 * @return what is wrong with it: an {@code extends} that names no embed or goes round in a circle, a text that is
	 * no message, a colour the palette does not have, or a value it inserts that {@code known} does not take; empty
	 * when nothing is
	 */
	@NotNull List<String> faults(@NotNull Embed embed, @NotNull Predicate<String> known);
}
