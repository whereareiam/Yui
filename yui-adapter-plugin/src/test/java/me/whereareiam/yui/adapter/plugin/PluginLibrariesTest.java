package me.whereareiam.yui.adapter.plugin;

import me.whereareiam.chassis.exception.ExtensionException;
import me.whereareiam.chassis.testing.ExtensionJar;
import org.example.greeting.Greeter;
import org.example.greeting.GreetingPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The libraries of Yui's plugins, downloaded without a plugin starting, on the loaders their starts give them: each
 * lands where the plugin's start looks for it, and a jar that is no plugin or a missing dependency stops the download.
 */
class PluginLibrariesTest {
	@TempDir
	Path folder;

	@Test
	void aPluginsLibraryIsDownloadedIntoYuisLibrariesWithoutThePluginStarting() throws Exception {
		Path library = ExtensionJar.of("letters.txt", "").with(Greeter.class).write(folder.resolve("source/letters-1.0.0.jar"));
		ExtensionJar.of("yui-plugin.yml", """
						id: greeting
						version: 1.0.0
						main: org.example.greeting.GreetingPlugin
						""")
				.with(GreetingPlugin.class)
				.file("META-INF/attache/greeting/attache.xml", """
						<?xml version="1.0" encoding="UTF-8"?>
						<attache-descriptor project-path=":greeting" project-name="greeting" add-maven-central="false">
						  <libraries>
						    <library group-id="org.example" artifact-id="letters" version="1.0.0">
						      <urls>
						        <url>%s</url>
						      </urls>
						    </library>
						  </libraries>
						</attache-descriptor>
						""".formatted(library.toUri()))
				.write(folder.resolve("plugins/greeting.jar"));

		new PluginLibraries(folder).fetch(folder.resolve("plugins"));

		assertTrue(Files.exists(folder.resolve("libraries/org/example/letters/1.0.0/letters-1.0.0.jar")));
		assertFalse(Files.exists(folder.resolve("plugins.yml")), "a download starts no plugin and records none");
	}

	@Test
	void aPluginWhoseDependencyIsMissingStopsTheDownload() throws Exception {
		// The download prepares each plugin on the loaders of its dependencies, as its start would; without the
		// dependency there is no loader to prepare it on, and an image built so would not start it.
		ExtensionJar.of("yui-plugin.yml", """
						id: greeting
						version: 1.0.0
						main: org.example.greeting.GreetingPlugin
						dependencies:
						  - id: onboarding
						    version: "^1"
						""")
				.with(GreetingPlugin.class)
				.write(folder.resolve("plugins/greeting.jar"));

		assertThrows(ExtensionException.class, () -> new PluginLibraries(folder).fetch(folder.resolve("plugins")));
	}

	@Test
	void aJarThatIsNoPluginStopsTheDownload() throws Exception {
		ExtensionJar.of("other.yml", "id: other").write(folder.resolve("plugins/other.jar"));

		assertThrows(ExtensionException.class, () -> new PluginLibraries(folder).fetch(folder.resolve("plugins")));
	}
}
