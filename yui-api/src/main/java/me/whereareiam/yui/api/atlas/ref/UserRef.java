package me.whereareiam.yui.api.atlas.ref;

import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.type.DiscordKind;
import org.jetbrains.annotations.NotNull;

/**
 * A user a setting names: an Atlas name with a user, or the user's id.
 *
 * <pre>{@code
 * private @NotNull UserRef user;   // user: staff
 * Set<Long> ids = atlas.ids(settings.getUser());
 * }</pre>
 */
public final class UserRef extends AtlasRef {
	private UserRef(@NotNull String text) {
		super(text);
	}

	/**
	 * @param text a name or an id
	 * @return the reference
	 */
	public static @NotNull UserRef of(@NotNull String text) {
		return new UserRef(text);
	}

	@Override
	public @NotNull AtlasKind kind() {
		return DiscordKind.USER;
	}
}
