package me.whereareiam.yui.api.config;

import lombok.AccessLevel;
import lombok.Getter;
import me.whereareiam.chassis.ExtensionContext;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.function.Supplier;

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
	@Autowired
	private ExtensionContext extension;

	/**
	 * The reader, to read a default written in code ({@link ConfigReader#parse}).
	 */
	@Autowired
	@Getter(AccessLevel.PROTECTED)
	private @NotNull ConfigReader reader;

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
	 * {@link #readMap(String, Class)}'s, whose entries may share a name across files; see
	 * {@link ConfigReader#readFolder}.
	 *
	 * @param name  the folder's name inside the plugin's folder, such as {@code lobbies}
	 * @param value the type of each entry
	 * @return each file's entries, by the file's path inside the folder without extension and with {@code /}
	 */
	protected <V> @NotNull Map<String, Map<String, V>> readFolder(@NotNull String name, @NotNull Class<V> value) {
		return readFolder(name, value, ConfigReader.Uniqueness.PER_FILE);
	}

	/**
	 * Reads every file of a folder inside the plugin's folder, its subfolders included; see
	 * {@link ConfigReader#readFolder}.
	 *
	 * <pre>{@code
	 * // lobbies/server.yml and lobbies/events/winter.yml, each lobby's name taken once
	 * Map<String, Map<String, Lobby>> files = readFolder("lobbies", Lobby.class, Uniqueness.ACROSS_FILES);
	 * files.get("events/winter").get("advent");
	 * }</pre>
	 *
	 * @param name       the folder's name inside the plugin's folder, such as {@code lobbies}
	 * @param value      the type of each entry
	 * @param uniqueness whether an entry's name may be taken again in another file
	 * @return each file's entries, by the file's path inside the folder without extension and with {@code /}
	 */
	protected <V> @NotNull Map<String, Map<String, V>> readFolder(
			@NotNull String name,
			@NotNull Class<V> value,
			@NotNull ConfigReader.Uniqueness uniqueness
	) {
		return reader.readFolder(extension.dataFolder().resolve(name), value, uniqueness);
	}

	/**
	 * Reads every file of a folder inside the plugin's folder, its subfolders included, each one a whole model like
	 * {@link #read(String, Object)}'s; see {@link ConfigReader#readFiles}.
	 *
	 * <pre>{@code
	 * // groups/reasons.yml and groups/software.yml
	 * Map<String, Group> groups = readFiles("groups", Group::new);
	 * }</pre>
	 *
	 * @param name     the folder's name inside the plugin's folder, such as {@code groups}
	 * @param defaults makes the values a missing setting of a file takes, once for each file
	 * @return each file's model, by the file's path inside the folder without extension and with {@code /}
	 */
	protected <V> @NotNull Map<String, V> readFiles(@NotNull String name, @NotNull Supplier<V> defaults) {
		return reader.readFiles(extension.dataFolder().resolve(name), defaults);
	}
}
