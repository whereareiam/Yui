package me.whereareiam.yui.common.plugin.part;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.action.ActionScanner;
import me.whereareiam.yui.common.scanner.ComponentListenerScanner;
import me.whereareiam.yui.common.scanner.ListenerScanner;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * A plugin's JDA listeners, its component listeners (buttons, menus), whose paths carry its id, and its actions,
 * named with its id ({@code tickets:open}).
 */
@Component
@Order(3)
@RequiredArgsConstructor
class ListenersPart implements PluginPart {
	private final @NotNull JDA jda;
	private final @NotNull ListenerScanner listeners;
	private final @NotNull ComponentListenerScanner components;
	private final @NotNull InteractionService interactions;
	private final @NotNull ActionScanner actions;

	@Override
	public AutoCloseable attach(ApplicationContext plugin, ExtensionContext extension) {
		List<ListenerAdapter> adapters = List.copyOf(plugin.getBeansOfType(ListenerAdapter.class).values());
		listeners.scan(plugin);
		components.scan(plugin);
		actions.scan(plugin);

		return () -> {
			actions.forget(extension.descriptor().getId());
			adapters.forEach(jda::removeEventListener);
			interactions.unregister(extension.descriptor().getId());
		};
	}
}
