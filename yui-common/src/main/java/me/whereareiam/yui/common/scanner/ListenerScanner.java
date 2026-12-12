package me.whereareiam.yui.common.scanner;

import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

/**
 * Attaches the {@link ListenerAdapter} beans of Yui's context to JDA, so they receive Discord's events. A plugin's own
 * are attached by its part.
 */
@Slf4j
@Service
public class ListenerScanner extends BaseContextScanner {
	private final JDA jda;

	public ListenerScanner(@NotNull ApplicationContext rootCtx, @NotNull JDA jda) {
		super(rootCtx);
		this.jda = jda;
	}

	@Override
	public void scan(@NotNull ApplicationContext context) {
		for (ListenerAdapter listener : context.getBeansOfType(ListenerAdapter.class).values()) {
			jda.addEventListener(listener);
			log.debug("Registered listener: {}", listener.getClass().getSimpleName());
		}
	}
}
