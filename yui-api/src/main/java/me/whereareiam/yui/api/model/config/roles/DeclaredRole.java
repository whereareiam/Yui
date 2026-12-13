package me.whereareiam.yui.api.model.config.roles;

import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A role of {@code roles/}: an existing role Yui takes over or one it makes, kept with its colour, whether it is shown
 * apart and mentionable, its permissions, and where it stands among the declared roles. Its name is a text of
 * {@code messages/<locale>/roles.yml}; without one, its key is its name.
 */
@Getter
@Setter
public class DeclaredRole {
	/**
	 * Where it stands among the declared roles, smallest highest; roles of one order follow their files.
	 */
	private int order;

	/**
	 * An existing role Yui takes over instead of making one: an Atlas name or an id. Read only until Yui keeps the role.
	 */
	private @Nullable String id;

	/**
	 * Its colour, such as {@code "#e67e22"}; without one it has none.
	 */
	private @Nullable String color;

	/**
	 * Whether its members are shown apart in the member list.
	 */
	private boolean hoist;

	/**
	 * Whether anyone may mention it.
	 */
	private boolean mentionable;

	/**
	 * The server's permissions it gives, by JDA's names, such as {@code MESSAGE_SEND}; none without them.
	 */
	private @NotNull List<Permission> permissions = new ArrayList<>();
}
