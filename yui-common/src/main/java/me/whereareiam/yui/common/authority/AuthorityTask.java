package me.whereareiam.yui.common.authority;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Brings Discord in line with {@code channels/} once plugins have started, so a channel's {@code requires:} list may
 * name their conditions, and the listeners are in place; a list that does not bind stops Yui's start with its path.
 */
@Component
@RequiredArgsConstructor
class AuthorityTask implements LifecycleTask {
	private final @NotNull Authority authority;
	private final @NotNull Registry<LifecycleTask> lifecycle;
	private final @NotNull Registry<Reloadable> reloadables;

	@PostConstruct
	void register() {
		lifecycle.register(this);
		reloadables.register(authority);
	}

	@Override
	public @NotNull String getName() {
		return "AUTHORITY";
	}

	@Override
	public @NotNull List<String> getDependencies() {
		return List.of("INIT_PLUGINS", "SCAN_JDA_LISTENERS", "SCAN_COMPONENT_LISTENERS");
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		authority.apply();

		return CompletableFuture.completedFuture(null);
	}

	@Override
	public @NotNull CompletableFuture<Void> stop() {
		authority.stop();

		return CompletableFuture.completedFuture(null);
	}
}
