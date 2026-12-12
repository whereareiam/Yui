package me.whereareiam.yui.common.plugin;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.plugin.PluginRegistrations;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Registers what a starting plugin holds, part by part (texts, condition types, listeners and actions, commands,
 * journeys, events), and undoes it the last first when the plugin stops. A part that fails to undo is logged; the others are still undone.
 * The plugin's context is kept in {@link PluginContexts} while its parts are attached, so each part takes only the
 * plugin's own beans; a part that fails to attach undoes what the parts before it registered.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultPluginRegistrations implements PluginRegistrations {
	private final @NotNull List<PluginPart> parts;
	private final @NotNull PluginContexts contexts;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Deque<AutoCloseable> undo = new ArrayDeque<>();
		undo.push(contexts.add(id, plugin));
		try {
			parts.forEach(part -> undo.push(part.attach(plugin, extension)));
		} catch (RuntimeException failure) {
			close(id, undo);
			throw failure;
		}

		log.info("[Plugins] Attached {}", id);

		return () -> close(id, undo);
	}

	private static void close(String id, Deque<AutoCloseable> undo) {
		while (!undo.isEmpty()) {
			try {
				undo.pop().close();
			} catch (Exception exception) {
				log.warn("[Plugins] Could not undo a registration of {}", id, exception);
			}
		}

		log.info("[Plugins] Detached {}", id);
	}
}
