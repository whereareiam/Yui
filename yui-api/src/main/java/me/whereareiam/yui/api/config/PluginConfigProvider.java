package me.whereareiam.yui.api.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.AccessLevel;
import lombok.Getter;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Base of a plugin's configuration providers: reads a file of the plugin's folder ({@code plugins/<id>/}) and reads it
 * again on {@code /reload} while the plugin runs.
 *
 * <pre>{@code
 * @Component
 * public class SettingsProvider extends PluginConfigProvider<OnboardingSettings> {
 *     protected OnboardingSettings load() {
 *         return read("settings", new OnboardingSettings());
 *     }
 *
 *     public Class<OnboardingSettings> getObjectType() {
 *         return OnboardingSettings.class;
 *     }
 * }
 * }</pre>
 *
 * @param <T> the model the file is written in
 */
public abstract class PluginConfigProvider<T> extends ConfigProvider<T> {
	private static final Set<String> EXTENSIONS = Set.of(".yml", ".yaml", ".json");

	@Autowired
	private ExtensionContext extension;

	/**
	 * The reader, to read a default written in code ({@link ConfigReader#parse}).
	 */
	@Autowired
	@Getter(AccessLevel.PROTECTED)
	private @NotNull ConfigReader reader;

	@Autowired
	private Registry<Reloadable> reloadables;

	@PostConstruct
	private void register() {
		reloadables.register(this);
	}

	@PreDestroy
	private void unregister() {
		reloadables.unregister(this);
	}

	/**
	 * @param name     the file's name inside the plugin's folder, without extension, such as {@code settings}
	 * @param defaults the values a missing setting takes
	 * @return the file's content, completed by the defaults
	 */
	protected @NotNull T read(@NotNull String name, @NotNull T defaults) {
		return reader.read(extension.dataFolder().resolve(name), defaults);
	}

	/**
	 * @param name  the file's name inside the plugin's folder, without extension, such as {@code topics}
	 * @param value the type of each entry
	 * @return the entries of a file whose top level is a map, in the file's order
	 */
	protected <V> @NotNull Map<String, V> readMap(@NotNull String name, @NotNull Class<V> value) {
		return reader.readMap(extension.dataFolder().resolve(name), value);
	}

	/**
	 * Reads every file of a folder inside the plugin's folder, its subfolders included, each one a map like
	 * {@link #readMap(String, Class)}'s. A missing folder has no files.
	 *
	 * <pre>{@code
	 * // posts/server.yml and posts/events/winter.yml
	 * Map<String, Map<String, Post>> files = readFolder("posts", Post.class);
	 * files.get("events/winter").get("advent");
	 * }</pre>
	 *
	 * @param name  the folder's name inside the plugin's folder, such as {@code posts}
	 * @param value the type of each entry
	 * @return each file's entries, by the file's path inside the folder without extension and with {@code /}, sorted
	 * by that path
	 */
	protected <V> @NotNull Map<String, Map<String, V>> readFolder(@NotNull String name, @NotNull Class<V> value) {
		Path folder = extension.dataFolder().resolve(name);
		if (!Files.isDirectory(folder)) return Map.of();

		Map<String, Map<String, V>> files = new LinkedHashMap<>();
		for (Path file : files(folder)) {
			String relative = folder.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
			String path = relative.substring(0, relative.lastIndexOf('.'));
			files.put(path, reader.readMap(folder.resolve(path), value));
		}

		return files;
	}

	private static List<Path> files(Path folder) {
		try (Stream<Path> walk = Files.walk(folder)) {
			return walk.filter(Files::isRegularFile)
					.filter(file -> EXTENSIONS.stream().anyMatch(file.getFileName().toString()::endsWith))
					.sorted()
					.toList();
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot list " + folder, e);
		}
	}
}
