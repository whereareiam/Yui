package me.whereareiam.yui.common.authority.access;

import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.common.config.provider.ChannelsProvider;
import org.jetbrains.annotations.NotNull;

/**
 * A {@link ChannelsProvider} that gives a fixed {@code channels.yml}, without a file.
 */
final class FixedChannels extends ChannelsProvider {
	private final @NotNull Channels channels;

	FixedChannels(@NotNull Channels channels) {
		this.channels = channels;
	}

	@Override
	protected @NotNull Channels load() {
		return channels;
	}
}
