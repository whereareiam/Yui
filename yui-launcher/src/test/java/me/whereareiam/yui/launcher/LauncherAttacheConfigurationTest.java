package me.whereareiam.yui.launcher;

import me.whereareiam.attache.type.VerbosityMode;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LauncherAttacheConfigurationTest {
	@Test
	void load_WithoutProperties_KeepsTheDefaults() {
		LauncherAttacheConfiguration configuration = LauncherAttacheConfiguration.load(new Properties());

		assertEquals(".libraries", configuration.getLibraryPath());
		assertEquals(VerbosityMode.SUMMARY, configuration.getVerbosityMode());
	}

	@Test
	void load_WithProperties_TakesThemTrimmed() {
		Properties properties = new Properties();
		properties.setProperty("attache.library-path", " libs ");
		properties.setProperty("attache.verbosity-mode", "verbose");

		LauncherAttacheConfiguration configuration = LauncherAttacheConfiguration.load(properties);

		assertEquals("libs", configuration.getLibraryPath());
		assertEquals(VerbosityMode.VERBOSE, configuration.getVerbosityMode());
	}

	@Test
	void load_WithBlankProperties_KeepsTheDefaults() {
		Properties properties = new Properties();
		properties.setProperty("attache.library-path", "  ");
		properties.setProperty("attache.verbosity-mode", "");

		LauncherAttacheConfiguration configuration = LauncherAttacheConfiguration.load(properties);

		assertEquals(".libraries", configuration.getLibraryPath());
		assertEquals(VerbosityMode.SUMMARY, configuration.getVerbosityMode());
	}

	@Test
	void load_WithAnUnknownVerbosityMode_Fails() {
		Properties properties = new Properties();
		properties.setProperty("attache.verbosity-mode", "chatty");

		assertThrows(IllegalArgumentException.class, () -> LauncherAttacheConfiguration.load(properties));
	}
}
