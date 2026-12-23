package me.whereareiam.yui.api.authority.type;

/**
 * Why a channel is kept with new entries, which decides whether members losing access at once wait for an operator.
 */
public enum AccessChange {
	/**
	 * The entries came from a file or from something that may have gone wrong, such as a plugin whose condition stopped:
	 * more members losing access at once than {@code authority.yml}'s {@code mass-take} wait for confirmation.
	 */
	CHECKED,

	/**
	 * A member chose the change, such as a room's owner closing it to invited members only: whoever loses access loses it
	 * at once.
	 */
	CHOSEN
}
