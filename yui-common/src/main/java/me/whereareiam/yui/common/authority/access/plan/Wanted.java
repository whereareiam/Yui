package me.whereareiam.yui.common.authority.access.plan;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;

/**
 * What a channel's entries ask for: the overwrites of roles, those of the members the roles do not cover, and the
 * members who pass but whose roles let them in.
 */
@Value
public class Wanted {
	/**
	 * The overwrite each member who passes and is not covered by roles should have.
	 */
	@NotNull Map<Long, Overwrite> members;

	/**
	 * The members who pass and whose roles let them in, so they need no overwrite of their own.
	 */
	@NotNull Set<Long> covered;

	/**
	 * The entries written by roles, with the overwrite of each role.
	 */
	@NotNull RoleEntries entries;

	/**
	 * Whether it covers every member of the channel: only such a check takes a role's overwrite, since that changes
	 * what every holder of the role sees.
	 */
	boolean whole;
}
