package me.whereareiam.yui.api.fact;

import lombok.Value;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One role a {@link FactSource} answers for a member: the role, whether the member holds it, and which value of the
 * fact it stands for. Yui gives the reason in the log, Discord's audit log and its own in one form, the fact and the
 * value: {@code language de}, {@code interests:topics gaming}, {@code onboarding:verified}.
 */
@Value
public class FactRole {
	/**
	 * The role, as a config file names it.
	 */
	@NotNull RoleRef role;

	/**
	 * Whether the member holds it.
	 */
	boolean held;

	/**
	 * The value of the fact the role stands for, such as a language or a topic; none when the fact has one role.
	 */
	@Nullable String value;
}
