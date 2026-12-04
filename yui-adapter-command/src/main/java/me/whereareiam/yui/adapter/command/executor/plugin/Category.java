package me.whereareiam.yui.adapter.command.executor.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.adapter.command.message.PluginMessages;
import me.whereareiam.yui.api.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * A view of {@code /plugin}: the plugins one action applies to, by their state. Enable lists those that do not run,
 * disable and reload those that do, rescan those still waiting or failed after it.
 */
@RequiredArgsConstructor
public enum Category {
	ENABLE(plugin -> plugin.getState() != ExtensionState.ENABLED, true),
	DISABLE(plugin -> plugin.getState() == ExtensionState.ENABLED, true),
	RELOAD(plugin -> plugin.getState() == ExtensionState.ENABLED, true),
	RESCAN(Category::waitingOrFailed, false);

	private final Predicate<InstalledExtension> applies;
	private final boolean selectable;

	/**
	 * @param action the action as {@code /plugin}'s buttons name it, such as {@code enable}
	 * @return its view, or {@code null} for no action of {@code /plugin}
	 */
	public static @Nullable Category of(@NotNull String action) {
		return Arrays.stream(values()).filter(category -> category.getAction().equals(action)).findFirst().orElse(null);
	}

	/**
	 * @return the action as {@code /plugin} and its buttons name it, such as {@code enable}
	 */
	public @NotNull String getAction() {
		return name().toLowerCase(Locale.ROOT);
	}

	/**
	 * @param plugin the texts of {@code /plugin}
	 * @return the texts of this view
	 */
	public @NotNull PluginMessages.View texts(@NotNull PluginMessages plugin) {
		return switch (this) {
			case ENABLE -> plugin.enable();
			case DISABLE -> plugin.disable();
			case RELOAD -> plugin.reload();
			case RESCAN -> plugin.rescan();
		};
	}

	/**
	 * @return whether each listed plugin gets a button that applies the action to it
	 */
	public boolean listsPlugins() {
		return selectable;
	}

	/**
	 * @param plugins Yui's plugins
	 * @return the plugins this view lists, by name
	 */
	public @NotNull List<InstalledExtension> candidates(@NotNull PluginManager plugins) {
		return plugins.plugins().stream()
				.filter(applies)
				.sorted(Comparator.comparing(plugin -> name(plugin).toLowerCase(Locale.ROOT)))
				.toList();
	}

	static String line(String format, int index, InstalledExtension plugin) {
		ExtensionDescriptor descriptor = plugin.getDescriptor();
		String authors = descriptor == null ? "" : String.join(", ", descriptor.getAuthors());
		String line = format
				.replace("<index>", String.valueOf(index))
				.replace("<name>", name(plugin))
				.replace("<version>", descriptor == null ? "?" : descriptor.getVersion().toString())
				.replace("<authors>", authors)
				.replace("<id>", plugin.getId())
				.replace("<reason>", reason(plugin));

		return line.trim();
	}

	static String name(InstalledExtension plugin) {
		return plugin.getDescriptor() == null ? plugin.getId() : plugin.getDescriptor().getName();
	}

	private static String reason(InstalledExtension plugin) {
		if (plugin.getFailure() != null) return String.valueOf(plugin.getFailure().getMessage());

		return String.join(", ", plugin.getWaitingFor());
	}

	private static boolean waitingOrFailed(InstalledExtension plugin) {
		return plugin.getState() == ExtensionState.WAITING || plugin.getState() == ExtensionState.FAILED;
	}
}
