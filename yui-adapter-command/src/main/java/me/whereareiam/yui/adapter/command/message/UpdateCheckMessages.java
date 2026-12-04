package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;

/**
 * {@code commands.update-check}: checking Yui and its plugins for updates.
 */
public interface UpdateCheckMessages {
	@Default("Check for updates to Yui core or loaded plugins")
	Message description();

	@Default("/yui update core")
	Message example();

	Variables variables();

	Check check();

	Selection selection();

	interface Variables {
		@Default("Target to check for updates (core, plugin, or all)")
		Message target();
	}

	interface Check {
		Core core();

		All all();

		Plugin plugin();

		Error error();
	}

	interface Core {
		@Default("Checking Updates")
		Message title();

		@Default({"Checking for updates to Yui core framework...", "Results will be available shortly."})
		Message description();
	}

	interface All {
		@Default("Checking all plugin updates")
		Message title();

		@Default({"Checking for updates to all loaded plugins...", "Results will be available shortly."})
		Message description();
	}

	interface Plugin {
		@Default("Checking plugin updates")
		Message title();

		@Default({"Checking for updates to the selected plugin...", "Results will be available shortly."})
		Message description();
	}

	interface Error {
		@Default("Update check failed")
		Message title();

		@Default({"An error occurred while checking for updates.", "Please try again later or check the logs for more details."})
		Message description();
	}

	interface Selection {
		@Default("Select plugin")
		Message title();

		@Default("Choose a plugin to check for updates:")
		Message description();

		@Default("Select a plugin to check for updates")
		Message placeholder();

		NoPlugins noPlugins();

		interface NoPlugins {
			@Default("No plugins loaded")
			Message title();

			@Default("There are no plugins currently loaded.")
			Message description();
		}
	}
}
