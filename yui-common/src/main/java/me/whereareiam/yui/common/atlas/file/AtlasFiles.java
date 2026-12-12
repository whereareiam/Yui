package me.whereareiam.yui.common.atlas.file;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Reads the files of a folder into an {@link AtlasIndex}: every file of the extension, in any folders, holds names, and
 * each name says what it is per kind, as one id or a list of ids.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AtlasFiles {
	/**
	 * @param root      the folder; without it Atlas has no names
	 * @param reader    reads one file as a tree
	 * @param extension the extension of the files, with its dot
	 * @return the names
	 * @throws IllegalStateException when a name is written in two files, is no key, or a value is no id, naming the file
	 */
	public static @NotNull AtlasIndex read(@NotNull Path root, @NotNull Function<Path, JsonNode> reader, @NotNull String extension) {
		if (!Files.isDirectory(root)) return new AtlasIndex(Map.of());

		Map<String, AtlasIndex.Entry> entries = new TreeMap<>();
		for (Path file : files(root, extension)) {
			String relative = root.relativize(file).toString().replace('\\', '/');
			Iterator<Map.Entry<String, JsonNode>> names = reader.apply(file).fields();
			while (names.hasNext()) {
				Map.Entry<String, JsonNode> name = names.next();
				AtlasIndex.Entry before = entries.putIfAbsent(name.getKey(), entry(relative, name.getKey(), name.getValue()));
				if (before != null)
					throw new IllegalStateException("atlas: " + name.getKey() + " is named in " + before.getFile() + " and " + relative);
			}
		}

		return new AtlasIndex(Collections.unmodifiableMap(entries));
	}

	private static List<Path> files(Path root, String extension) {
		try (Stream<Path> walk = Files.walk(root)) {
			return walk.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().endsWith(extension))
					.sorted()
					.toList();
		} catch (IOException exception) {
			throw new UncheckedIOException("atlas/ cannot be read", exception);
		}
	}

	private static AtlasIndex.Entry entry(String file, String name, JsonNode kinds) {
		String path = "atlas/" + file + ": " + name;
		if (!StyleColor.NAME.matcher(name).matches())
			throw new IllegalStateException(path + " is no name; write lower case letters, digits and -");
		if (!kinds.isObject()) throw new IllegalStateException(path + " says what it is per kind, such as role: \"123…\"");

		Map<String, Set<Long>> ids = new LinkedHashMap<>();
		kinds.fields().forEachRemaining(kind -> ids.put(kind.getKey(), ids(path + "." + kind.getKey(), kind.getValue())));

		return new AtlasIndex.Entry(file, Collections.unmodifiableMap(ids));
	}

	private static Set<Long> ids(String path, JsonNode value) {
		Set<Long> ids = new LinkedHashSet<>();
		Iterable<JsonNode> values = value.isArray() ? value : List.of(value);
		for (JsonNode id : values) {
			String text = id.asText().trim();
			if (text.isEmpty() || !text.chars().allMatch(Character::isDigit))
				throw new IllegalStateException(path + ": '" + text + "' is no id; write the id in quotes, such as \"123456789012345678\"");
			ids.add(Long.parseLong(text));
		}

		return Collections.unmodifiableSet(ids);
	}
}
