package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.update-check}: checking Yui and its plugins for updates.
 */
public interface UpdateCheckMessages {
	@Default("Check for updates to Yui core or loaded plugins")
	@NotNull Message description();

	@Default("/yui update core")
	@NotNull Message example();

	@NotNull Variables variables();

	@NotNull Check check();

	@NotNull Selection selection();

	interface Variables {
		@Default("Target to check for updates (core, plugin, or all)")
		@NotNull Message target();
	}

	interface Check {
		@NotNull Core core();

		@NotNull All all();

		@NotNull Plugin plugin();

		@NotNull Error error();
	}

	interface Core {
		@Default("Checking Updates")
		@NotNull Message title();

		@Default({"Checking for updates to Yui core framework...", "Results will be available shortly."})
		@NotNull Message description();
	}

	interface All {
		@Default("Checking all plugin updates")
		@NotNull Message title();

		@Default({"Checking for updates to all loaded plugins...", "Results will be available shortly."})
		@NotNull Message description();
	}

	interface Plugin {
		@Default("Checking plugin updates")
		@NotNull Message title();

		@Default({"Checking for updates to the selected plugin...", "Results will be available shortly."})
		@NotNull Message description();
	}

	interface Error {
		@Default("Update check failed")
		@NotNull Message title();

		@Default({"An error occurred while checking for updates.", "Please try again later or check the logs for more details."})
		@NotNull Message description();
	}

	interface Selection {
		@Default("Select plugin")
		@NotNull Message title();

		@Default("Choose a plugin to check for updates:")
		@NotNull Message description();

		@Default("Select a plugin to check for updates")
		@NotNull Message placeholder();

		@NotNull NoPlugins noPlugins();

		interface NoPlugins {
			@Default("No plugins loaded")
			@NotNull Message title();

			@Default("There are no plugins currently loaded.")
			@NotNull Message description();
		}
	}
}
