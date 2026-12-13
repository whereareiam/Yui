package me.whereareiam.yui.api.dialog;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * One page of a {@link Dialog} or a {@link HostedDialog}: what it shows, and what it asks through a form, a menu, a
 * member menu, or several. Yui adds Back, Next and Cancel under it. A page may apply only to some answers, such as a
 * page that picks roles only once the user chose to limit something to roles; Back and Next pass over a page that does
 * not apply. A hosted dialog saves the answers after each change, so a page's {@code answered}, {@code chosen} and
 * {@code picked} only fill the state, and saving is the dialog's.
 *
 * @param <S> the dialog's state, which each page reads and fills
 */
public interface DialogPage<S> {
	/**
	 * @param state the answers so far
	 * @param user  the user, in whose language it is written
	 * @return what the page shows
	 */
	@NotNull MessageEmbed show(@NotNull S state, @NotNull Fluctlight user);

	/**
	 * @param state the answers so far
	 * @return whether the page applies to them; one that does not is passed over and not counted
	 */
	default boolean applies(@NotNull S state) {
		return true;
	}

	/**
	 * The inputs of the page's form; none when it has no form.
	 *
	 * @param state the answers so far, to fill the inputs with
	 * @param user  the user
	 * @return the inputs, at most five
	 */
	default @NotNull List<DialogField> fields(@NotNull S state, @NotNull Fluctlight user) {
		return List.of();
	}

	/**
	 * The form was sent.
	 *
	 * @param state  the answers so far, to be filled
	 * @param values the inputs' texts by their ids
	 */
	default void answered(@NotNull S state, @NotNull Map<String, String> values) {
	}

	/**
	 * The options of the page's menu; none when it has no menu.
	 *
	 * @param state the answers so far, to mark the chosen option
	 * @param user  the user
	 * @return the options, at most 25
	 */
	default @NotNull List<SelectOption> choices(@NotNull S state, @NotNull Fluctlight user) {
		return List.of();
	}

	/**
	 * How many options the menu takes at once: one by default, or more for a menu that picks several, which then also
	 * takes none.
	 *
	 * @param state the answers so far
	 * @return the most options chosen at once, at least one
	 */
	default int most(@NotNull S state) {
		return 1;
	}

	/**
	 * The options chosen in the menu changed.
	 *
	 * @param state  the answers so far, to be filled
	 * @param values the chosen options' values: one for a menu that takes one, any number up to {@link #most} otherwise
	 */
	default void chosen(@NotNull S state, @NotNull List<String> values) {
	}

	/**
	 * How many members the page's member menu lets the user pick, such as others to include; none when it has no such
	 * menu.
	 *
	 * @param state the answers so far
	 * @param user  the user
	 * @return the most members it picks, up to 25; 0 for no member menu
	 */
	default int people(@NotNull S state, @NotNull Fluctlight user) {
		return 0;
	}

	/**
	 * The members the user picked in the member menu, replacing those picked before; none when they cleared it.
	 *
	 * @param state  the answers so far, to be filled
	 * @param people the picked members, by user id
	 */
	default void picked(@NotNull S state, @NotNull List<Long> people) {
	}

	/**
	 * @param state the answers so far
	 * @return whether the user may go on to the next page
	 */
	default boolean complete(@NotNull S state) {
		return true;
	}
}
