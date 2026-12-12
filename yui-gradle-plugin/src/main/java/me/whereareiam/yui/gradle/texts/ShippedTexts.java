package me.whereareiam.yui.gradle.texts;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Compares the locales shipped beside the defaults with the defaults, key by key: every locale holds every key and no
 * other, and inserts no value its default does not have. A text whose key a limit names, the defaults' too, is at most
 * that long. A locale folder is read as Semantica reads one: the path of
 * a file is the prefix of its keys; JSON and YAML alike, a list of strings being one text of several lines.
 */
final class ShippedTexts {
	private ShippedTexts() {
	}

	/**
	 * @param defaults the folder of the defaults' locale
	 * @param shipped  the folder that holds a folder per shipped locale
	 * @param limits   the most characters of a text, by a pattern its whole key matches
	 * @return each mismatch, as {@code <locale> <key>: <what>}
	 */
	static List<String> mismatches(Path defaults, Path shipped, Map<String, Integer> limits) {
		Map<String, String> declared = texts(defaults);
		List<String> mismatches = new ArrayList<>();
		lengths(YuiTexts.DEFAULT_LOCALE, declared, limits, mismatches);

		for (Path locale : locales(shipped)) {
			String name = locale.getFileName().toString();
			Map<String, String> texts = texts(locale);
			Set<String> keys = new TreeSet<>(declared.keySet());
			keys.addAll(texts.keySet());

			keys.forEach(key -> compare(name, key, declared.get(key), texts.get(key), mismatches));
			lengths(name, texts, limits, mismatches);
		}

		return mismatches;
	}

	private static void compare(String locale, String key, String fallback, String text, List<String> mismatches) {
		if (fallback == null) {
			mismatches.add(locale + " " + key + ": no such text is declared");
			return;
		}
		if (text == null) {
			mismatches.add(locale + " " + key + ": missing");
			return;
		}

		Set<String> allowed = MessageArguments.of(fallback);
		MessageArguments.of(text).stream()
				.filter(argument -> !allowed.contains(argument))
				.forEach(argument -> mismatches.add(locale + " " + key + ": inserts {" + argument + "}, which its default does not"));
	}

	private static void lengths(String locale, Map<String, String> texts, Map<String, Integer> limits, List<String> mismatches) {
		texts.forEach((key, text) -> limits.forEach((pattern, most) -> {
			if (key.matches(pattern) && text.length() > most)
				mismatches.add(locale + " " + key + ": is " + text.length() + " characters long, at most " + most + " fit");
		}));
	}

	private static List<Path> locales(Path shipped) {
		if (!Files.isDirectory(shipped)) return List.of();

		try (Stream<Path> folders = Files.list(shipped)) {
			return folders.filter(Files::isDirectory)
					.filter(folder -> !folder.getFileName().toString().equals(YuiTexts.DEFAULT_LOCALE))
					.sorted()
					.toList();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static Map<String, String> texts(Path locale) {
		Map<String, String> texts = new TreeMap<>();
		if (!Files.isDirectory(locale)) return texts;

		try (Stream<Path> files = Files.walk(locale)) {
			for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
				String relative = locale.relativize(file).toString().replace('\\', '/');
				read(relative.substring(0, relative.lastIndexOf('.')).replace('/', '.'), file, texts);
			}
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}

		return texts;
	}

	// JSON is read as YAML, which it is a part of.
	private static void read(String prefix, Path file, Map<String, String> texts) throws IOException {
		try (Reader reader = Files.newBufferedReader(file)) {
			flatten(prefix, new Yaml(new SafeConstructor(new LoaderOptions())).load(reader), texts);
		}
	}

	private static void flatten(String key, Object node, Map<String, String> texts) {
		switch (node) {
			case Map<?, ?> map -> map.forEach((name, value) -> flatten(key + "." + name, value, texts));
			case List<?> lines -> texts.put(key, String.join("\n", lines.stream().map(String::valueOf).toList()));
			case null -> texts.put(key, "");
			default -> texts.put(key, String.valueOf(node));
		}
	}
}
