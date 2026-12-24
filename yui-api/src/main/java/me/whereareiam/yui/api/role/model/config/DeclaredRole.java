package me.whereareiam.yui.api.role.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.conditia.model.Requirements;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A role of {@code roles/}: an existing role Yui takes over or one it makes, given to the members its {@code when} says.
 * Yui keeps what is written of it: its colour, whether it is shown apart and mentionable, its permissions, where it stands
 * among the declared roles, and its name, a text of {@code messages/<locale>/roles.yml}. What is not written stays as it
 * is in Discord; a role Yui makes starts without it, named by its key.
 */
@Getter
@Setter
public class DeclaredRole {
	/**
	 * Where it stands among the declared roles, smallest highest; roles of one order follow their files. Without it, it stays
	 * where it is.
	 */
	private @Nullable Integer order;

	/**
	 * An existing role Yui takes over instead of making one: an Atlas name or an id. Read only until Yui keeps the role.
	 */
	private @Nullable String id;

	/**
	 * Its colour, such as {@code "#e67e22"}.
	 */
	private @Nullable String color;

	/**
	 * Whether its members are shown apart in the member list.
	 */
	private @Nullable Boolean hoist;

	/**
	 * Whether anyone may mention it.
	 */
	private @Nullable Boolean mentionable;

	/**
	 * The server's permissions it gives, by JDA's names, such as {@code MESSAGE_SEND}; an empty list for none.
	 */
	private @Nullable List<Permission> permissions;

	/**
	 * Who holds it: a {@code requires:} list of facts about the member. Yui gives it to whoever passes and takes it from
	 * whoever no longer does, as the facts change; without it, Yui never gives or takes the role.
	 */
	private @Nullable Requirements when;
}
