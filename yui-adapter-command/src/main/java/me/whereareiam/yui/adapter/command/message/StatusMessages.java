package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;

/**
 * {@code commands.status}: Yui's runtime and its plugins. {@code <plugins>} in the description is where the plugins'
 * list goes; a plugin's line names its {@code <name>}, {@code <version>}, {@code <authors>}, {@code <id>},
 * {@code <jar>} and {@code <status>}.
 */
public interface StatusMessages {
	@Default("Show Yui runtime environment and debug information")
	Message description();

	@Default("/yui status")
	Message example();

	Overview overview();

	interface Overview {
		@Default("Yui Status")
		Message title();

		@Default({
				"Runtime status and diagnostics for Yui.",
				"Use this to verify environment, plugins, and localization.",
				"",
				"<plugins>"
		})
		Message description();

		Plugins plugins();

		Fields fields();
	}

	interface Plugins {
		@Default("**Plugins**")
		Message title();

		@Default("No plugins loaded")
		Message empty();

		@Default("<name> v<version> - <authors> (id: <id>) (jar: <jar>) [<status>]")
		Message format();

		States status();
	}

	interface States {
		@Default("ENABLED")
		Message enabled();

		@Default("DISABLED")
		Message disabled();

		@Default("WAITING")
		Message waiting();

		@Default("FAILED")
		Message failed();
	}

	interface Fields {
		Memory memory();

		Cpu cpu();

		Java java();

		Os os();

		Locale locale();
	}

	interface Memory {
		@Default("Memory")
		Message title();

		@Default({"Used: {used} / {allocated} ({percent}%)", "Max: {max}"})
		Message value(String used, String allocated, int percent, String max);
	}

	interface Cpu {
		@Default("CPU")
		Message title();

		@Default({"Process: {process}", "Cores: {cores}"})
		Message value(String process, int cores);
	}

	interface Java {
		@Default("Java")
		Message title();

		@Default({"Runtime: {runtime}", "Vendor: {vendor}", "VM: {vm}"})
		Message value(String runtime, String vendor, String vm);
	}

	interface Os {
		@Default("OS")
		Message title();

		@Default("System: {system}")
		Message value(String system);
	}

	interface Locale {
		@Default("Locale")
		Message title();

		@Default({"Default: {defaultLocale}", "Available: {available}"})
		Message value(String defaultLocale, String available);
	}
}
