package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.plugin}: managing plugins. In a view's description {@code <list>} is where its plugins go; a
 * plugin's line names its {@code <index>}, {@code <name>}, {@code <version>}, {@code <authors>}, {@code <id>} and,
 * after a rescan, {@code <reason>}.
 */
public interface PluginMessages {
	@Default("Manage bot plugins")
	@NotNull Message description();

	@Default("/yui plugin enable Cardinal")
	@NotNull Message example();

	@NotNull Variables variables();

	@NotNull Controls controls();

	@NotNull Main main();

	@NotNull Enable enable();

	@NotNull Disable disable();

	@NotNull Reload reload();

	@NotNull Rescan rescan();

	@NotNull Action action();

	interface Variables {
		@Default("The action to perform on a specific plugin")
		@NotNull Message action();

		@Default("The plugin's id")
		@NotNull Message plugin();
	}

	interface Controls {
		@Default("Enable")
		@NotNull Message enable();

		@Default("Disable")
		@NotNull Message disable();

		@Default("Reload")
		@NotNull Message reload();

		@Default("Rescan")
		@NotNull Message rescan();

		@Default("Reload all")
		@NotNull Message reloadAll();
	}

	interface Main {
		@Default("Plugin Information")
		@NotNull Message title();

		@Default({
				"Here you can manage the plugins of the bot.",
				"",
				"Use the buttons below to enable, disable or reload plugins.",
				"Rescan the plugins folder to install jars added since.",
				""
		})
		@NotNull Message description();

		@Default({"<index>. <name> [v<version>]", " <authors>"})
		@NotNull Message format();

		@NotNull Fields fields();

		interface Fields {
			@Default("Active [{count}]")
			@NotNull Message enabled(int count);

			@Default("Disabled [{count}]")
			@NotNull Message disabled(int count);

			@Default("Waiting or failed [{count}]")
			@NotNull Message waiting(int count);
		}
	}

	/**
	 * A view of the plugins one action applies to.
	 */
	interface View {
		@NotNull Message title();

		@NotNull Message empty();

		@NotNull Message description();

		@NotNull Message format();
	}

	interface Enable extends View {
		@Override
		@Default("Enable Plugins")
		Message title();

		@Override
		@Default("No plugins available to enable")
		Message empty();

		@Override
		@Default({"Here you can enable plugins that are currently disabled.", "", "<list>"})
		Message description();

		@Override
		@Default({"<index>. <name> [v<version>]", " <authors>"})
		Message format();
	}

	interface Disable extends View {
		@Override
		@Default("Disable Plugins")
		Message title();

		@Override
		@Default("No plugins available to disable")
		Message empty();

		@Override
		@Default({"Here you can disable plugins that are currently enabled.", "", "<list>"})
		Message description();

		@Override
		@Default({"<index>. <name> [v<version>]", " <authors>"})
		Message format();
	}

	interface Reload extends View {
		@Override
		@Default("Reload Plugins")
		Message title();

		@Override
		@Default("No plugin is running")
		Message empty();

		@Override
		@Default({"Reloading reads a plugin's jar again and starts it, and the plugins that depend on it, anew.", "", "<list>"})
		Message description();

		@Override
		@Default({"<index>. <name> [v<version>]", " <authors>"})
		Message format();
	}

	interface Rescan extends View {
		@Override
		@Default("Rescanned the Plugins Folder")
		Message title();

		@Override
		@Default("Every plugin runs or is turned off")
		Message empty();

		@Override
		@Default({"Jars added to the plugins folder are installed. These plugins wait or failed:", "", "<list>"})
		Message description();

		@Override
		@Default("<index>. <name>: <reason>")
		Message format();
	}

	interface Action {
		@Default("Action failed for {actionName}")
		@NotNull Message errorTitle(@NotNull String actionName);

		@NotNull ReloadAll reload();
	}

	interface ReloadAll {
		@NotNull Confirmation confirmation();

		@NotNull Cancelled cancelled();

		@NotNull Error error();

		interface Confirmation {
			@Default("Confirm Plugins Reload")
			@NotNull Message title();

			@Default({
					"You are about to reload all plugins.",
					"",
					"• Unload all currently loaded plugins",
					"• Reload plugins from disk",
					"• Re-enable plugins based on configuration",
					"",
					"This may briefly interrupt plugin features."
			})
			@NotNull Message description();
		}

		interface Cancelled {
			@Default("Plugins Reload Cancelled")
			@NotNull Message title();

			@Default("No changes were made.")
			@NotNull Message description();
		}

		interface Error {
			@Default("Plugins Reload Failed")
			@NotNull Message title();

			@Default("An error occurred while reloading plugins.")
			@NotNull Message description();
		}
	}
}
