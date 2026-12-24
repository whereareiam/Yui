package me.whereareiam.yui.links.api.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What a member reads where Links asks them to link an account, in their language.
 */
@Value
public class LinkInvitation {
	@NotNull String title;

	/**
	 * How to link the account.
	 */
	@NotNull String description;

	/**
	 * The label of the button that begins it.
	 */
	@NotNull String button;

	/**
	 * The address of the page the button opens, where the account is linked; none when the source answers the click
	 * itself.
	 */
	@Nullable String page;
}
