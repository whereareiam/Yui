package me.whereareiam.yui.api.dialog;

import lombok.Builder;
import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One text input of a dialog page's form, which Discord shows as a pop-up when the user chooses to fill it in.
 */
@Value
@Builder
public class DialogField {
	/**
	 * Names the input; the answers come back by it.
	 */
	@NotNull String id;

	/**
	 * What the user reads above the input.
	 */
	@NotNull String label;

	/**
	 * A text over several lines rather than one.
	 */
	boolean paragraph;

	/**
	 * Whether the form cannot be sent without it.
	 */
	boolean required;

	/**
	 * What the input holds when the form opens, such as the answer given before; null for none.
	 */
	@Nullable String value;

	/**
	 * The most characters it takes; Discord allows up to 4000.
	 */
	@Builder.Default
	int maxLength = 4000;
}
