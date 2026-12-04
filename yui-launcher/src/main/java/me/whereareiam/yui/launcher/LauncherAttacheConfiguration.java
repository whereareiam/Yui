package me.whereareiam.yui.launcher;

import lombok.AccessLevel;
import lombok.Getter;
import me.whereareiam.attache.type.VerbosityMode;
import org.jetbrains.annotations.NotNull;

import java.util.Properties;
import java.util.function.Consumer;

/**
 * How {@link YuiLauncher} loads Yui's libraries before Spring is there to read Attache's settings: the folder they are
 * kept in and how much the loading logs, each taken from a system property ({@code attache.library-path},
 * {@code attache.verbosity-mode}) where one is set.
 */
@Getter(AccessLevel.PACKAGE)
final class LauncherAttacheConfiguration {
	private @NotNull String libraryPath = ".libraries";
	private @NotNull VerbosityMode verbosityMode = VerbosityMode.SUMMARY;

	static @NotNull LauncherAttacheConfiguration load(@NotNull Properties properties) {
		LauncherAttacheConfiguration configuration = new LauncherAttacheConfiguration();
		configuration.apply(properties);

		return configuration;
	}

	private void apply(Properties properties) {
		apply(properties, "attache.library-path", value -> libraryPath = value);
		apply(properties, "attache.verbosity-mode", value -> verbosityMode = parseVerbosityMode(value));
	}

	private void apply(Properties properties, String key, Consumer<String> consumer) {
		String value = properties.getProperty(key);
		if (value == null || value.isBlank()) return;

		consumer.accept(value.trim());
	}

	private VerbosityMode parseVerbosityMode(String value) {
		return VerbosityMode.of(value)
				.orElseThrow(() -> new IllegalArgumentException("attache.verbosity-mode names no verbosity mode: " + value));
	}
}
