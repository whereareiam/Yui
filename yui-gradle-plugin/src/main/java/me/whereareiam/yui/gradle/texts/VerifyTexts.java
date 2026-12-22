package me.whereareiam.yui.gradle.texts;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.IgnoreEmptyDirectories;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;

/**
 * Fails when a locale shipped beside the defaults lacks a declared text, holds one nobody declared or one that is no
 * valid message, inserts a value its default does not have, never shows one its default always shows, or lacks a plural
 * form its language needs, and when a text, a default too, is longer than a limit allows; the report lists each, as {@code <locale> <key>: <what>}.
 */
@CacheableTask
public abstract class VerifyTexts extends DefaultTask {
	/** The defaults the processor wrote, {@code META-INF/semantica/en-US} of the compiled classes. */
	@InputFiles
	@IgnoreEmptyDirectories
	@PathSensitive(PathSensitivity.RELATIVE)
	public abstract DirectoryProperty getDefaults();

	/** The folder of the shipped locales, {@code src/main/resources/META-INF/semantica}. */
	@InputFiles
	@IgnoreEmptyDirectories
	@PathSensitive(PathSensitivity.RELATIVE)
	public abstract DirectoryProperty getShipped();

	/** The most characters of a text, by a pattern its whole key matches, such as Discord's 100 for a command's description. */
	@Input
	public abstract MapProperty<String, Integer> getLimits();

	/** Where the mismatches are written. */
	@OutputFile
	public abstract RegularFileProperty getReport();

	@TaskAction
	public void verify() {
		List<String> mismatches = ShippedTexts.mismatches(
				getDefaults().get().getAsFile().toPath(),
				getShipped().get().getAsFile().toPath(),
				getLimits().get()
		);

		try {
			Files.writeString(getReport().get().getAsFile().toPath(), mismatches.isEmpty() ? "The texts match.\n" : String.join("\n", mismatches) + "\n");
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}

		if (!mismatches.isEmpty())
			throw new GradleException("The shipped texts do not match their defaults:\n - " + String.join("\n - ", mismatches));
	}
}
