package me.whereareiam.yui.api.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * One role of a change {@link me.whereareiam.yui.api.service.FactRoles} makes: the role, whether the member holds it
 * now, and the fact it follows.
 */
@Value
public class FactRole {
	/**
	 * The id of the role in Yui's guild, such as one a config file names.
	 */
	@NotNull String roleId;

	/**
	 * Whether the member holds it now.
	 */
	boolean held;

	/**
	 * What the role stands for, for the log and the audit trail, such as {@code language de}.
	 */
	@NotNull String fact;
}
