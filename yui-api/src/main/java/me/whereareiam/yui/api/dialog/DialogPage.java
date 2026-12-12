package me.whereareiam.yui.api.dialog;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * One page of a {@link Dialog}: what it shows, and what it asks through a form, a menu, a member menu, or several. Yui adds Back, Next and
 * Cancel under it.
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
	 * An option of the menu was chosen.
	 *
	 * @param state the answers so far, to be filled
	 * @param value the chosen option's value
	 */
	default void chosen(@NotNull S state, @NotNull String value) {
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
