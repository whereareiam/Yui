package me.whereareiam.yui.api.atlas.ref;

import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.type.DiscordKind;
import org.jetbrains.annotations.NotNull;

/**
 * A channel a setting names: an Atlas name with a channel, or the channel's id.
 *
 * <pre>{@code
 * private @NotNull ChannelRef channel;   // channel: staff
 * Set<Long> ids = atlas.ids(settings.getChannel());
 * }</pre>
 */
public final class ChannelRef extends AtlasRef {
	private ChannelRef(@NotNull String text) {
		super(text);
	}

	/**
	 * @param text a name or an id
	 * @return the reference
	 */
	public static @NotNull ChannelRef of(@NotNull String text) {
		return new ChannelRef(text);
	}

	@Override
	public @NotNull AtlasKind kind() {
		return DiscordKind.CHANNEL;
	}
}
