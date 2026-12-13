package me.whereareiam.yui.common.authority.access.plan;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;

/**
 * What a channel has when it is checked: its overwrites of members and of roles, which of them Yui wrote, and who
 * holds the roles that matter to the check.
 */
@Value
public class Present {
	/**
	 * The members' overwrites, by member; in a private thread, its members, each with what they should have.
	 */
	@NotNull Map<Long, Overwrite> members;

	/**
	 * The members whose overwrite Yui wrote, or whom it added to a private thread.
	 */
	@NotNull Set<Long> writtenMembers;

	/**
	 * The roles' overwrites, {@code @everyone}'s aside, by role.
	 */
	@NotNull Map<Long, Overwrite> roles;

	/**
	 * The roles whose overwrite Yui wrote.
	 */
	@NotNull Set<Long> writtenRoles;

	/**
	 * The members holding each role the check writes or Yui wrote, by role.
	 */
	@NotNull Map<Long, Set<Long>> holders;
}
