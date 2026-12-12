package me.whereareiam.yui.api.atlas.ref;

import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.type.DiscordKind;
import org.jetbrains.annotations.NotNull;

/**
 * A emoji a setting names: an Atlas name with a emoji, or the emoji's id.
 *
 * <pre>{@code
 * private @NotNull EmojiRef emoji;   // emoji: staff
 * Set<Long> ids = atlas.ids(settings.getEmoji());
 * }</pre>
 */
public final class EmojiRef extends AtlasRef {
	private EmojiRef(@NotNull String text) {
		super(text);
	}

	/**
	 * @param text a name or an id
	 * @return the reference
	 */
	public static @NotNull EmojiRef of(@NotNull String text) {
		return new EmojiRef(text);
	}

	@Override
	public @NotNull AtlasKind kind() {
		return DiscordKind.EMOJI;
	}
}
