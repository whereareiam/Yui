package me.whereareiam.yui.common.scanner;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.common.server.ServerEvents;
import net.dv8tion.jda.api.hooks.EventListener;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

/**
 * Attaches the {@link EventListener} beans of Yui's context to its server's events. A plugin's own
 * are attached by its part.
 */
@Slf4j
@Service
public class ListenerScanner extends BaseContextScanner {
	private final ServerEvents events;

	public ListenerScanner(@NotNull ApplicationContext rootCtx, @NotNull ServerEvents events) {
		super(rootCtx);
		this.events = events;
	}

	@Override
	public void scan(@NotNull ApplicationContext context) {
		for (EventListener listener : context.getBeansOfType(EventListener.class).values()) {
			events.attach(listener);
			log.debug("Registered listener: {}", listener.getClass().getSimpleName());
		}
	}
}
