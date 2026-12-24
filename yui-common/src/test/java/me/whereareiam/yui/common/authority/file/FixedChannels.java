package me.whereareiam.yui.common.authority.file;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.channel.model.config.Channels;
import org.jetbrains.annotations.NotNull;

/**
 * The channels of {@code channels/} in a test, as the test declares them.
 */
@RequiredArgsConstructor
public final class FixedChannels extends ChannelsProvider {
	private final @NotNull Channels channels;

	@Override
	protected @NotNull Channels load() {
		return channels;
	}
}
