package me.whereareiam.yui.api.role.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.conditia.model.Requirements;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A role of {@code roles/}: an existing role Yui takes over or one it makes, kept with its colour, whether it is shown
 * apart and mentionable, its permissions, and where it stands among the declared roles, and given to the members its
 * {@code when} says. Its name is a text of {@code messages/<locale>/roles.yml}; without one, its key is its name.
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
	/**
	 * Who holds it: a {@code requires:} list of facts about the member. Yui gives it to whoever passes and takes it from
	 * whoever no longer does, as the facts change; without it, Yui never gives or takes the role.
	 */
	private @Nullable Requirements when;
}
