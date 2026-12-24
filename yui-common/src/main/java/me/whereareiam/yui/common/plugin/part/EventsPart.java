package me.whereareiam.yui.common.plugin.part;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.event.Cancellable;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.PayloadApplicationEvent;
import org.springframework.context.event.ApplicationContextEvent;
import org.springframework.context.event.ApplicationEventMulticaster;
import org.springframework.context.support.AbstractApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Yui's events in a plugin's context. Spring hands a plugin's events up to Yui's context but never Yui's down, so each
 * event Yui's context sees (its own and every plugin's) is multicast to the plugin's listeners too, except those the
 * plugin published itself, which its listeners already had, and the contexts' own lifecycle events. Spring wraps a
 * plain event anew on its way up, so the plugin's own are known by their payload, marked on the publishing thread.
 *
 * <p>A plugin whose listener fails is logged and holds up neither Yui nor the other plugins, except on a
 * {@link Cancellable} event: what it announces does not happen when a listener that may stop it fails.</p>
 */
@Slf4j
@Component
@Order(6)
@RequiredArgsConstructor
class EventsPart implements PluginPart {
	private final @NotNull ConfigurableApplicationContext yui;

	@Override
	public AutoCloseable attach(ApplicationContext plugin, ExtensionContext extension) {
		ApplicationEventMulticaster listeners = plugin.getBean(
				AbstractApplicationContext.APPLICATION_EVENT_MULTICASTER_BEAN_NAME,
				ApplicationEventMulticaster.class
		);

		// What the plugin publishes passes its own listeners first, on the publishing thread, then goes up to Yui.
		ThreadLocal<ApplicationEvent> published = new ThreadLocal<>();
		ApplicationListener<ApplicationEvent> mark = published::set;
		ApplicationListener<ApplicationEvent> forward = event -> {
			if (event instanceof ApplicationContextEvent) return;

			boolean own = published.get() != null && samePublication(published.get(), event);
			published.remove();
			if (own) return;

			try {
				hand(event, listeners, extension);
			} finally {
				published.remove();
			}
		};

		listeners.addApplicationListener(mark);
		yui.addApplicationListener(forward);

		return () -> {
			yui.removeApplicationListener(forward);
			listeners.removeApplicationListener(mark);
		};
	}

	// What a listener may still stop fails with it; what already happened is only told, so nobody else pays for a failure.
	private static void hand(ApplicationEvent event, ApplicationEventMulticaster listeners, ExtensionContext extension) {
		Object told = event instanceof PayloadApplicationEvent<?> wrapped ? wrapped.getPayload() : event;
		if (told instanceof Cancellable) {
			listeners.multicastEvent(event);
			return;
		}

		try {
			listeners.multicastEvent(event);
		} catch (RuntimeException exception) {
			log.error("[Plugins] A listener of '{}' failed on {}", extension.descriptor().getId(), told.getClass().getSimpleName(),
					exception);
		}
	}

	// A plain event goes up as it is; a payload is wrapped anew, so two of them are one publication by their payload.
	private static boolean samePublication(ApplicationEvent marked, ApplicationEvent seen) {
		if (marked instanceof PayloadApplicationEvent<?> first && seen instanceof PayloadApplicationEvent<?> second)
			return first.getPayload() == second.getPayload();

		return marked == seen;
	}
}
