package me.whereareiam.yui.common.deadline;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.deadline.prompt.AnswererCheck;
import me.whereareiam.yui.common.plugin.PluginContexts;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A plugin's own {@link AnswererCheck}s, under its id ({@code rooms:guests}). Once the plugin stops, the prompts that name
 * them let nobody answer until it is back.
 */
@Component
@Order(10)
@RequiredArgsConstructor
class PromptsPart implements PluginPart {
	private final @NotNull PromptAnswerers answerers;
	private final @NotNull PluginContexts contexts;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Deque<AutoCloseable> registered = new ArrayDeque<>();
		contexts.ownBeans(plugin, extension, AnswererCheck.class)
				.forEach(check -> registered.push(answerers.register(id + ":" + check.getId(), check)));

		return () -> {
			while (!registered.isEmpty()) registered.pop().close();
		};
	}
}
