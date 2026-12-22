package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.status}: Yui's runtime and its plugins, a line each, with a mark of its state before its id.
 */
public interface StatusMessages {
	@Default("Show Yui runtime environment and debug information")
	@NotNull Message description();

	@Default("/yui status")
	@NotNull Message example();

	@NotNull Variables variables();

	@NotNull Overview overview();

	@NotNull Origins origins();

	interface Variables {
		@Default("A configuration file, such as settings, to see which file each of its settings comes from")
		@NotNull Message file();
	}

	/**
	 * Which file each setting of one configuration file comes from.
	 */
	interface Origins {
		@Default("Where the settings of {file} come from")
		@NotNull Message title(@NotNull String file);

		@Default("No file names a setting of it, so every one takes its default.")
		@NotNull Message empty();

		@Default("Name a file as its path in the configuration folder, without its extension, such as settings or plugins/feeds/feeds.")
		@NotNull Message invalid();

		@Default("`{setting}` · {file}")
		@NotNull Message line(@NotNull String setting, @NotNull String file);
	}

	interface Overview {
		@Default("Yui Status")
		@NotNull Message title();

		@Default({
				"Runtime status and diagnostics for Yui.",
				"Use this to verify environment, plugins, and localization."
		})
		@NotNull Message description();

		@NotNull Plugins plugins();

		@NotNull Fields fields();
	}

	interface Plugins {
		@Default("Plugins")
		@NotNull Message title();

		@Default("No plugins loaded")
		@NotNull Message empty();

		@Default("{mark} {id} · {version}")
		@NotNull Message line(@NotNull String mark, @NotNull String id, @NotNull String version);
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
