package me.whereareiam.yui.common.message.embed;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * Lays one embed over another, slot by slot: what the upper one sets wins, and what it leaves unset is the lower one's.
 * An author and a footer are laid over each other the same way; fields go as a whole.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class EmbedSlots {
	/**
	 * @param upper    the embed whose slots win
	 * @param lower    the embed that fills the rest
	 * @param withBase whether the upper one's {@code extends} is laid over the lower one's too, as for two embeds of one
	 *                 name; otherwise the result takes the lower one's, as for an embed and the one it extends
	 * @return a new embed
	 */
	static @NotNull Embed over(@NotNull Embed upper, @NotNull Embed lower, boolean withBase) {
		Embed embed = new Embed();
		embed.setBase(withBase ? pick(upper, lower, Embed::getBase) : lower.getBase());
		embed.setColor(pick(upper, lower, Embed::getColor));
		embed.setAuthor(author(upper.getAuthor(), lower.getAuthor()));

		embed.setTitle(pick(upper, lower, Embed::getTitle));
		embed.setLink(pick(upper, lower, Embed::getLink));
		embed.setDescription(pick(upper, lower, Embed::getDescription));
		embed.setFields(pick(upper, lower, Embed::getFields));

		embed.setThumbnail(pick(upper, lower, Embed::getThumbnail));
		embed.setImage(pick(upper, lower, Embed::getImage));
		embed.setFooter(footer(upper.getFooter(), lower.getFooter()));
		embed.setTimestamp(pick(upper, lower, Embed::getTimestamp));

		return embed;
	}

	private static @Nullable Embed.Author author(@Nullable Embed.Author upper, @Nullable Embed.Author lower) {
		if (upper == null || lower == null) return upper == null ? lower : upper;

		Embed.Author author = new Embed.Author();
		author.setName(pick(upper, lower, Embed.Author::getName));
		author.setUrl(pick(upper, lower, Embed.Author::getUrl));
		author.setIcon(pick(upper, lower, Embed.Author::getIcon));

		return author;
	}

	private static @Nullable Embed.Footer footer(@Nullable Embed.Footer upper, @Nullable Embed.Footer lower) {
		if (upper == null || lower == null) return upper == null ? lower : upper;

		Embed.Footer footer = new Embed.Footer();
		footer.setText(pick(upper, lower, Embed.Footer::getText));
		footer.setIcon(pick(upper, lower, Embed.Footer::getIcon));

		return footer;
	}

	private static <S, T> @Nullable T pick(S upper, S lower, Function<S, @Nullable T> slot) {
		T value = slot.apply(upper);

		return value != null ? value : slot.apply(lower);
	}
}
