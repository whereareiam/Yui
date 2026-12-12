package me.whereareiam.yui.common.deadline;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.common.plugin.PluginContexts;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A plugin's own {@link DeadlineAction}s, under its id ({@code onboarding:expire}). The deadlines that waited for them run;
 * once the plugin stops, its deadlines wait for it again.
 */
@Component
@Order(9)
@RequiredArgsConstructor
class DeadlinesPart implements PluginPart {
	private final @NotNull DefaultDeadlines deadlines;
	private final @NotNull PluginContexts contexts;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Deque<AutoCloseable> registered = new ArrayDeque<>();
		contexts.ownBeans(plugin, extension, DeadlineAction.class)
				.forEach(action -> registered.push(deadlines.register(id + ":" + action.getId(), action)));

		return () -> {
			while (!registered.isEmpty()) registered.pop().close();
		};
	}
}
