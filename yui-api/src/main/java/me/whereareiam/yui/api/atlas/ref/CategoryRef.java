package me.whereareiam.yui.api.atlas.ref;

import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.type.DiscordKind;
import org.jetbrains.annotations.NotNull;

/**
 * A category a setting names: an Atlas name with a category, or the category's id.
 *
 * <pre>{@code
 * private @NotNull CategoryRef category;   // category: staff
 * Set<Long> ids = atlas.ids(settings.getCategory());
 * }</pre>
 */
public final class CategoryRef extends AtlasRef {
	private CategoryRef(@NotNull String text) {
		super(text);
	}

	/**
	 * @param text a name or an id
	 * @return the reference
	 */
	public static @NotNull CategoryRef of(@NotNull String text) {
		return new CategoryRef(text);
	}

	@Override
	public @NotNull AtlasKind kind() {
		return DiscordKind.CATEGORY;
	}
}
