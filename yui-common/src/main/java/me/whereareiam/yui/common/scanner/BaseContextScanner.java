package me.whereareiam.yui.common.scanner;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;

/**
 * Base scanner providing a root application context and a convenience no-arg scan method
 * that delegates to {@link #scan(ApplicationContext)} using the root context.
 */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class BaseContextScanner {
	protected final @NotNull ApplicationContext rootCtx;

	public void scan() {
		scan(rootCtx);
	}

	/**
	 * Scans the beans of one context, Yui's own or a plugin's, and registers what it finds.
	 *
	 * @param ctx the context whose beans are scanned
	 */
	public abstract void scan(@NotNull ApplicationContext ctx);
}
