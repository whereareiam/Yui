package me.whereareiam.yui.common.role;

import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.NotNull;

/**
 * A role as a member should hold it, by its {@code when}.
 */
@Value
class HeldRole {
	/**
	 * The role, by its key of {@code roles/}.
	 */
	@NotNull RoleRef role;
	/**
	 * Whether the member holds it.
	 */
	boolean held;
	/**
	 * The conditions it follows, the reason in the log and Discord's audit log.
	 */
	@NotNull String reason;
}
