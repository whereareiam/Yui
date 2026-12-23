package me.whereareiam.yui.common.configuration;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.config.ConfigPath;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Lists the files of a configuration folder, those of the shared folder and of the server's own as one: a file both
 * hold is listed once and read as one.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConfigFolder {
	/**
	 * @param folder    the folder; one that is nowhere has no files
	 * @param extension the extension of the files, with its dot
	 * @return each file's path inside the folder, with {@code /} and its extension, its subfolders' included, sorted
	 */
	public static @NotNull List<String> files(@NotNull ConfigPath folder, @NotNull String extension) {
		return folder.getLayers().stream()
				.filter(Files::isDirectory)
				.flatMap(layer -> below(layer, extension).stream())
				.distinct()
				.sorted()
				.toList();
	}

	private static List<String> below(Path folder, String extension) {
		try (Stream<Path> walk = Files.walk(folder)) {
			return walk.filter(Files::isRegularFile)
					.map(file -> folder.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/"))
					.filter(path -> path.endsWith(extension))
					.toList();
		} catch (IOException exception) {
			throw new UncheckedIOException("Cannot list " + folder, exception);
		}
	}
}
