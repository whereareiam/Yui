package me.whereareiam.yui.api.atlas.ref;

import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.type.DiscordKind;
import org.jetbrains.annotations.NotNull;

/**
 * A role a setting names: an Atlas name with a role, or the role's id.
 *
 * <pre>{@code
 * private @NotNull RoleRef role;   // role: staff
 * Set<Long> ids = atlas.ids(settings.getRole());
 * }</pre>
 */
public final class RoleRef extends AtlasRef {
	private RoleRef(@NotNull String text) {
		super(text);
	}

	/**
	 * @param text a name or an id
	 * @return the reference
	 */
	public static @NotNull RoleRef of(@NotNull String text) {
		return new RoleRef(text);
	}

	@Override
	public @NotNull AtlasKind kind() {
		return DiscordKind.ROLE;
	}
}
