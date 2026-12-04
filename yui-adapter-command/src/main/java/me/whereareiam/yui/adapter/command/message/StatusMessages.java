package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.status}: Yui's runtime and its plugins. {@code <plugins>} in the description is where the plugins'
 * list goes; a plugin's line names its {@code <name>}, {@code <version>}, {@code <authors>}, {@code <id>},
 * {@code <jar>} and {@code <status>}.
 */
public interface StatusMessages {
	@Default("Show Yui runtime environment and debug information")
	@NotNull Message description();

	@Default("/yui status")
	@NotNull Message example();

	@NotNull Overview overview();

	interface Overview {
		@Default("Yui Status")
		@NotNull Message title();

		@Default({
				"Runtime status and diagnostics for Yui.",
				"Use this to verify environment, plugins, and localization.",
				"",
				"<plugins>"
		})
		@NotNull Message description();

		@NotNull Plugins plugins();

		@NotNull Fields fields();
	}

	interface Plugins {
		@Default("**Plugins**")
		@NotNull Message title();

		@Default("No plugins loaded")
		@NotNull Message empty();

		@Default("<name> v<version> - <authors> (id: <id>) (jar: <jar>) [<status>]")
		@NotNull Message format();

		@NotNull States status();
	}

	interface States {
		@Default("ENABLED")
		@NotNull Message enabled();

		@Default("DISABLED")
		@NotNull Message disabled();

		@Default("WAITING")
		@NotNull Message waiting();

		@Default("FAILED")
		@NotNull Message failed();
	}

	interface Fields {
		@NotNull Memory memory();

		@NotNull Cpu cpu();

		@NotNull Java java();

		@NotNull Os os();

		@NotNull Locale locale();
	}

	interface Memory {
		@Default("Memory")
		@NotNull Message title();

		@Default({"Used: {used} / {allocated} ({percent}%)", "Max: {max}"})
		@NotNull Message value(@NotNull String used, @NotNull String allocated, int percent, @NotNull String max);
	}

	interface Cpu {
		@Default("CPU")
		@NotNull Message title();

		@Default({"Process: {process}", "Cores: {cores}"})
		@NotNull Message value(@NotNull String process, int cores);
	}

	interface Java {
		@Default("Java")
		@NotNull Message title();

		@Default({"Runtime: {runtime}", "Vendor: {vendor}", "VM: {vm}"})
		@NotNull Message value(@NotNull String runtime, @NotNull String vendor, @NotNull String vm);
	}

	interface Os {
		@Default("OS")
		@NotNull Message title();

		@Default("System: {system}")
		@NotNull Message value(@NotNull String system);
	}

	interface Locale {
		@Default("Locale")
		@NotNull Message title();

		@Default({"Default: {defaultLocale}", "Available: {available}"})
		@NotNull Message value(@NotNull String defaultLocale, @NotNull String available);
	}
}
