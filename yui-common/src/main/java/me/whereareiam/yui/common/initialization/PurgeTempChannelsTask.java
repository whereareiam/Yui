package me.whereareiam.yui.common.initialization;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.common.conversation.open.ChannelOpener;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * The startup task that removes the temporary channels a previous run of Yui left behind, through the
 * {@link ChannelOpener} that opens them.
 */
@Component
@RequiredArgsConstructor
public class PurgeTempChannelsTask implements LifecycleTask {
	private final @NotNull ChannelOpener channels;
	private final @NotNull Registry<LifecycleTask> lifecycleRegistry;

	@PostConstruct
	public void registerSelf() {
		lifecycleRegistry.register(this);
	}

	@Override
	public String getName() {
		return "PURGE_TEMP_CHANNELS";
	}

	@Override
	public CompletableFuture<Void> start() {
		return channels.purge();
	}
}
