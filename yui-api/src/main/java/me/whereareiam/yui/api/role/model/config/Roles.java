package me.whereareiam.yui.api.role.model.config;

import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The files of {@code roles/} read together: the roles Yui makes or takes over and keeps, by key, highest first. Each
 * key is also an Atlas name of a role, so {@code role:} conditions may name it.
 *
 * <pre>{@code
 * # roles/projects.yml
 * anvil:
 *   color: "#e67e22"
 *   mentionable: true
 *   when: [ { interests:picked: anvil } ]
 * forgejo-theme:
 *   id: "123456789012345678"
 * }</pre>
 */
public class Roles {
	private final @NotNull Map<String, DeclaredRole> roles;

	public Roles() {
		this(Map.of());
	}

	/**
	 * @param roles the roles by key, highest first
	 */
	public Roles(@NotNull Map<String, DeclaredRole> roles) {
		this.roles = Collections.unmodifiableMap(new LinkedHashMap<>(roles));
	}

	/**
	 * @return the roles by key, highest first
	 */
	public @NotNull Map<String, DeclaredRole> all() {
		return roles;
	}
}
