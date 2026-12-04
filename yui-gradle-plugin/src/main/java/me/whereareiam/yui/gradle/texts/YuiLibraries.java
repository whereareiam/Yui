package me.whereareiam.yui.gradle.texts;

import org.gradle.api.GradleException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * The libraries of the Yui this Gradle plugin was built with, written from Yui's version catalog into
 * {@code yui-libraries.properties} when it was built.
 */
final class YuiLibraries {
	private static final String FILE = "yui-libraries.properties";

	private YuiLibraries() {
	}

	/**
	 * @return the coordinates of Yui's Semantica processor, such as
	 * {@code me.whereareiam.semantica:semantica-processor:0.2.0}
	 */
	static String semanticaProcessor() {
		return read().getProperty("semantica-processor");
	}

	private static Properties read() {
		try (InputStream file = YuiLibraries.class.getResourceAsStream(FILE)) {
			if (file == null) throw new GradleException("The Yui Gradle plugin was built without " + FILE);

			Properties libraries = new Properties();
			libraries.load(file);
			return libraries;
		} catch (IOException exception) {
			throw new GradleException("Cannot read " + FILE + " of the Yui Gradle plugin", exception);
		}
	}
}
