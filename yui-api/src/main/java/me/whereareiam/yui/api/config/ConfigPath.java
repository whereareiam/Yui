package me.whereareiam.yui.api.config;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Where a file or folder of configuration lies for one server: in the folder every server shares and, over it, in the
 * server's own. {@link ConfigReader} reads both as one, so whoever reads configuration names a place once and never
 * asks which folder holds it.
 *
 * <pre>{@code
 * ConfigPath server = ConfigPath.of(data, data.resolve("servers/friends"));
 * // settings.yml, then servers/friends/settings.yml over it
 * Settings settings = reader.read(server.resolve("settings"), new Settings());
 * }</pre>
 */
@Getter
@EqualsAndHashCode
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConfigPath {
	/**
	 * The same place in each folder, the shared one first; a later one goes over the earlier ones.
	 */
	private final @NotNull List<Path> layers;

	/**
	 * @param layers the folders, the shared one first
	 * @return the place these folders are together
	 */
	public static @NotNull ConfigPath of(@NotNull Path... layers) {
		if (layers.length == 0) throw new IllegalArgumentException("A place of configuration lies in at least one folder");

		return new ConfigPath(List.of(layers));
	}

	/**
	 * @param name a file or folder inside this one, or a path to it with {@code /}
	 * @return its place, in every folder this one lies in
	 */
	public @NotNull ConfigPath resolve(@NotNull String name) {
		return new ConfigPath(layers.stream().map(layer -> layer.resolve(name)).toList());
	}

	/**
	 * @return the last segment, the same in every folder
	 */
	public @NotNull String name() {
		return layers.getLast().getFileName().toString();
	}

	/**
	 * Finds a file or folder that is taken as a whole instead of being read with the shared one below it, such as a text
	 * in Markdown.
	 *
	 * @return the server's own when there is one, otherwise the shared one, or empty when neither exists
	 */
	public @NotNull Optional<Path> find() {
		return layers.reversed().stream().filter(Files::exists).findFirst();
	}

	@Override
	public String toString() {
		return layers.getLast().toString();
	}
}
