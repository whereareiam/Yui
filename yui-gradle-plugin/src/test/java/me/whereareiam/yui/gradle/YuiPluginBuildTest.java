package me.whereareiam.yui.gradle;

import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Builds a plugin with an -api of its own on a real Gradle build and reads its jar.
 */
class YuiPluginBuildTest {
	@TempDir
	Path project;

	private static final String REPOSITORIES = """
			repositories {
			    mavenCentral()
			    maven("https://registry.whereareiam.me/maven/packages")
			}
			""";

	@Test
	void theJar_HoldsTheDescriptorAndTheBundledModule() throws IOException {
		write("settings.gradle.kts", """
				rootProject.name = "greeting"
				include("greeting-api")
				""");
		write("build.gradle.kts", """
				plugins { id("me.whereareiam.yui.plugin") }
				version = "1.2.0"
				yuiPlugin {
				    id.set("greeting")
				    main.set("org.example.Greeting")
				    dependencies.add("onboarding")
				    optionalDependencies.add("assistant")
				    exports.add("org.example.api")
				    updates.set("GITHUB:example/greeting")
				}
				dependencies { bundled(project(":greeting-api")) }
				""" + REPOSITORIES);
		write("src/main/java/org/example/Greeting.java", "package org.example; public class Greeting {}");
		write("greeting-api/build.gradle.kts", "plugins { `java-library` }\n" + REPOSITORIES);
		write("greeting-api/src/main/java/org/example/api/Greeter.java", "package org.example.api; public interface Greeter {}");

		GradleRunner.create().withProjectDir(project.toFile()).withPluginClasspath().withArguments("jar").build();

		try (ZipFile jar = new ZipFile(project.resolve("build/libs/greeting-1.2.0.jar").toFile())) {
			assertNotNull(jar.getEntry("org/example/api/Greeter.class"));
			assertEquals("""
					id: greeting
					version: "1.2.0"
					main: org.example.Greeting
					dependencies:
					  - id: onboarding
					  - { id: assistant, optional: true }
					exports:
					  - org.example.api
					updater:
					  release: { provider: GITHUB, id: example/greeting }
					""", new String(jar.getInputStream(jar.getEntry("yui-plugin.yml")).readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	@Test
	void theJar_HoldsTheDefaultsOfTheDeclaredMessages() throws IOException {
		write("settings.gradle.kts", "rootProject.name = \"greeting\"");
		write("build.gradle.kts", """
				plugins { id("me.whereareiam.yui.plugin") }
				version = "1.0.0"
				yuiPlugin {
				    id.set("greeting")
				    main.set("org.example.Greeting")
				}
				dependencies { compileOnly("me.whereareiam.semantica:semantica-api:%s") }
				""".formatted(System.getProperty("semantica.version")) + REPOSITORIES);
		write("src/main/java/org/example/HelloMessages.java", """
				package org.example;

				import me.whereareiam.semantica.Message;
				import me.whereareiam.semantica.declaration.Default;
				import me.whereareiam.semantica.declaration.Messages;

				@Messages("greeting.hello")
				public interface HelloMessages {
				    @Default("Hello {mention}")
				    Message reply(String mention);
				}
				""");

		GradleRunner.create().withProjectDir(project.toFile()).withPluginClasspath().withArguments("jar").build();

		try (ZipFile jar = new ZipFile(project.resolve("build/libs/greeting-1.0.0.jar").toFile())) {
			assertNotNull(jar.getEntry("org/example/GeneratedHelloMessages.class"));
			String defaults = new String(jar.getInputStream(jar.getEntry("META-INF/semantica/en-US/greeting/hello.json")).readAllBytes(), StandardCharsets.UTF_8);
			assertTrue(defaults.contains("Hello {mention}"), defaults);
		}
	}

	@Test
	void aRussianTextWithoutFewAndMany_FailsVerifyTexts() throws IOException {
		write("settings.gradle.kts", "rootProject.name = \"greeting\"");
		write("build.gradle.kts", """
				plugins { id("me.whereareiam.yui.plugin") }
				version = "1.0.0"
				yuiPlugin {
				    id.set("greeting")
				    main.set("org.example.Greeting")
				}
				dependencies { compileOnly("me.whereareiam.semantica:semantica-api:%s") }
				""".formatted(System.getProperty("semantica.version")) + REPOSITORIES);
		write("src/main/java/org/example/HelloMessages.java", """
				package org.example;

				import me.whereareiam.semantica.Message;
				import me.whereareiam.semantica.declaration.Default;
				import me.whereareiam.semantica.declaration.Messages;

				@Messages("greeting.hello")
				public interface HelloMessages {
				    @Default("{count, plural, one {# member} other {# members}}")
				    Message waiting(int count);
				}
				""");
		write("src/main/resources/META-INF/semantica/ru/greeting/hello.yml", "waiting: \"{count, plural, one {# участник} other {# участника}}\"\n");

		String output = GradleRunner.create().withProjectDir(project.toFile()).withPluginClasspath().withArguments("verifyTexts").buildAndFail().getOutput();

		assertTrue(output.contains("ru greeting.hello.waiting: The plural 'count' lacks few, many"), output);
	}

	@Test
	void aVersionThatIsNoSemanticOne_StopsTheBuild() throws IOException {
		write("settings.gradle.kts", "rootProject.name = \"greeting\"");
		write("build.gradle.kts", """
				plugins { id("me.whereareiam.yui.plugin") }
				version = "dev"
				yuiPlugin {
				    id.set("greeting")
				    main.set("org.example.Greeting")
				}
				""");

		String output = GradleRunner.create().withProjectDir(project.toFile()).withPluginClasspath().withArguments("yuiPluginDescriptor").buildAndFail().getOutput();

		assertTrue(output.contains("A plugin's version is a semantic version"), output);
	}

	@Test
	void aPluginBothNeededAndOptional_StopsTheBuild() throws IOException {
		write("settings.gradle.kts", "rootProject.name = \"greeting\"");
		write("build.gradle.kts", """
				plugins { id("me.whereareiam.yui.plugin") }
				version = "1.2.0"
				yuiPlugin {
				    id.set("greeting")
				    main.set("org.example.Greeting")
				    dependencies.add("assistant")
				    optionalDependencies.add("assistant")
				}
				""");

		String output = GradleRunner.create().withProjectDir(project.toFile()).withPluginClasspath().withArguments("yuiPluginDescriptor").buildAndFail().getOutput();

		assertTrue(output.contains("lists assistant in both dependencies and optionalDependencies"), output);
	}

	private void write(String path, String content) throws IOException {
		Path file = project.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}
}
