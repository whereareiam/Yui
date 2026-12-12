package me.whereareiam.yui.api.config;

import me.whereareiam.yui.api.Reloadable;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.FactoryBean;

/**
 * Reusable base for configuration providers.
 * Provides lazy get(), reload(), template registration, and post-load hooks. Being a {@link Reloadable} bean, it is
 * read again on {@code /yui reload}, before whatever builds on it.
 * <p>
 * API consumers can extend this and implement {@link #load()}.
 */
public abstract class ConfigProvider<T> implements Reloadable, FactoryBean<T> {
	private T value;
	private boolean templatesRegistered;

	public @NotNull T get() {
		if (value != null) return value;

		ensureTemplatesRegistered();
		value = load();

		return value;
	}

	@Override
	public void reload() {
		ensureTemplatesRegistered();
		value = load();
	}

	@Override
	public @NotNull Stage stage() {
		return Stage.FILE;
	}

	private void ensureTemplatesRegistered() {
		if (templatesRegistered) return;
		registerTemplate();
		templatesRegistered = true;
	}

	/**
	 * Implementations must load the configuration object (e.g., from disk).
	 */
	protected abstract @NotNull T load();

	/**
	 * Override to register templates before the first load. Default is no-op.
	 */
	protected void registerTemplate() {
	}

	// FactoryBean bridge
	@Override
	public T getObject() {
		return get();
	}

	@Override
	public boolean isSingleton() {
		return true;
	}

	@Override
	public abstract Class<T> getObjectType();
}
