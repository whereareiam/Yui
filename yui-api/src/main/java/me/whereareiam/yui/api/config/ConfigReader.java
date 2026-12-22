package me.whereareiam.yui.api.config;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Reads configuration the way Yui reads its own: YAML with Yui's value types (durations such as {@code 1d}, colours,
 * locales), environment variables in strings ({@code ${TOKEN}}) and a single value where a list is expected. A file is
 * never written; what it leaves out takes the defaults.
 *
 * <p>A place is a {@link ConfigPath}, so a file is what the shared folder and the server's own say together: the
 * server's goes over the shared one of the same path, sections and maps entry by entry, every other value, lists among
 * them, as a whole. A folder holds the files of both.</p>
 *
 * <pre>{@code
 * Settings settings = reader.read(folder.resolve("settings"), new Settings());
 * Map<String, Topic> topics = reader.readMap(folder.resolve("topics"), Topic.class);
 * Map<String, Map<String, Lobby>> lobbies = reader.readFolder(folder.resolve("lobbies"), Lobby.class, Uniqueness.ACROSS_FILES);
 * Requirements requires = reader.parse("- audience: moderator", Requirements.class);
 * }</pre>
 */
public interface ConfigReader {
	/**
	 * @param file     the file, without its extension
	 * @param defaults the values a missing setting takes, also returned whole when there is no such file
	 * @param <T>      the model the file is written in
	 * @return the file's content, completed by the defaults
	 */
	<T> @NotNull T read(@NotNull ConfigPath file, @NotNull T defaults);

	/**
	 * Reads a file whose top level is a map, entries the installation names itself ({@code development:},
	 * {@code minecraft:}), each read as the value type.
	 *
	 * @param file  the file, without its extension
	 * @param value the type of each entry
	 * @param <V>   the entries' type
	 * @return the entries by key, in the file's order; empty when there is no such file. An entry a server's file writes
	 * as {@code null} is taken away
	 * @throws IllegalArgumentException when an entry does not fit the type
	 */
	<V> @NotNull Map<String, V> readMap(@NotNull ConfigPath file, @NotNull Class<V> value);

	/**
	 * Reads every file of a folder, its subfolders included, each one a map like {@link #readMap}'s. Each path inside
	 * the folder and each entry's name is a {@link ConfigId}, since they name texts; a missing folder has no files.
	 *
	 * <pre>{@code
	 * // lobbies/server.yml and lobbies/events/winter.yml
	 * Map<String, Map<String, Lobby>> files = reader.readFolder(folder.resolve("lobbies"), Lobby.class, Uniqueness.ACROSS_FILES);
	 * files.get("events/winter").get("advent");
	 * }</pre>
	 *
	 * @param folder     the folder
	 * @param value      the type of each entry
	 * @param uniqueness whether an entry's name may be taken again in another file
	 * @param <V>        the entries' type
	 * @return each file's entries, by the file's path inside the folder without extension and with {@code /}, sorted
	 * by that path
	 * @throws IllegalArgumentException when an entry does not fit the type, named by its file, a path or name is no
	 *                                  id, or a name is taken in two files that must not share one
	 */
	<V> @NotNull Map<String, Map<String, V>> readFolder(
			@NotNull ConfigPath folder,
			@NotNull Class<V> value,
			@NotNull Uniqueness uniqueness
	);

	/**
	 * Reads every file of a folder, its subfolders included, each one a whole model like {@link #read}'s, completed by
	 * the defaults. Each path inside the folder is a {@link ConfigId}; a missing folder has no files.
	 *
	 * <pre>{@code
	 * // groups/reasons.yml and groups/software.yml
	 * Map<String, Group> groups = reader.readFiles(folder.resolve("groups"), Group::new);
	 * groups.get("software").getItems();
	 * }</pre>
	 *
	 * @param folder   the folder
	 * @param defaults makes the values a missing setting of a file takes, once for each file
	 * @param <T>      the model each file is written in
	 * @return each file's model, by the file's path inside the folder without extension and with {@code /}, sorted by
	 * that path
	 * @throws IllegalArgumentException when a path is no id
	 */
	<T> @NotNull Map<String, T> readFiles(@NotNull ConfigPath folder, @NotNull Supplier<T> defaults);

	/**
	 * Reads a value written in code, such as a default list of requirements.
	 *
	 * @param yaml the value as YAML
	 * @param type the type to read it as
	 * @param <T>  the type
	 * @return the value
	 * @throws IllegalArgumentException when the YAML does not fit the type
	 */
	<T> @NotNull T parse(@NotNull String yaml, @NotNull Class<T> type);

	/**
	 * Where the names of a folder's entries must differ.
	 */
	enum Uniqueness {
		/**
		 * Within each file, as a map's keys always do; two files may name the same entry.
		 */
		PER_FILE,

		/**
		 * Across every file of the folder, for entries that are known by their name alone.
		 */
		ACROSS_FILES
	}
}
