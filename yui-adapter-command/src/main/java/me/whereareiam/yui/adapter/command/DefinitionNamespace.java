package me.whereareiam.yui.adapter.command;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationContext;

/**
 * The namespace the definition ids of one context are tracked under: a plugin's context holds the plugin's
 * {@link ExtensionContext}, and its ids are tracked as {@code <pluginId>:<id>}; Yui's own context holds none.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class DefinitionNamespace {
	/**
	 * The plugin the context belongs to, or {@code null} for Yui's own.
	 */
	@Getter
	private final @Nullable String pluginId;

	/**
	 * @param context a context whose commands are registered
	 * @return its namespace
	 */
	static @NotNull DefinitionNamespace of(@NotNull ApplicationContext context) {
		String[] extensions = context.getBeanNamesForType(ExtensionContext.class);
		if (extensions.length == 0) return new DefinitionNamespace(null);

		ExtensionContext extension = context.getBean(extensions[0], ExtensionContext.class);

		return new DefinitionNamespace(extension.descriptor().getId());
	}

	/**
	 * @param id a definition id
	 * @return the id it is tracked under
	 */
	@NotNull String qualify(@NotNull String id) {
		return pluginId != null ? pluginId + ":" + id : id;
	}

	/**
	 * @param trackedId an id as it is tracked
	 * @return the definition id it stands for
	 */
	@NotNull String unqualify(@NotNull String trackedId) {
		if (pluginId != null && trackedId.startsWith(pluginId + ":")) return trackedId.substring(pluginId.length() + 1);

		return trackedId;
	}
}
