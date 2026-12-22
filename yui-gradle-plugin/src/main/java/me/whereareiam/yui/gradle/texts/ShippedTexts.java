package me.whereareiam.yui.gradle.texts;

import me.whereareiam.semantica.catalog.Catalog;
import me.whereareiam.semantica.common.check.PluralFormCheck;
import me.whereareiam.semantica.exception.SyntaxException;
import me.whereareiam.semantica.issue.Check;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Compares the locales shipped beside the defaults with the defaults, key by key: every locale holds every key and no
 * other, each text is a valid message, inserts no value its default does not have, and has every plural form its
 * language needs. A text whose key a limit names, the defaults' too, is at most that long. Texts are parsed and their
 * plurals checked by Semantica, as when Yui starts. A locale folder is read as Semantica reads one: the path of
 * a file is the prefix of its keys; JSON and YAML alike, a list of strings being one text of several lines.
 */
final class ShippedTexts {
	private static final Syntax SYNTAX = new IcuSyntax();
	private static final Check PLURAL_FORMS = new PluralFormCheck();

	private ShippedTexts() {
	}

	/**
	 * @param defaults the folder of the defaults' locale
	 * @param shipped  the folder that holds a folder per shipped locale
	 * @param limits   the most characters of a text, by a pattern its whole key matches
	 * @return each mismatch, as {@code <locale> <key>: <what>}, sorted
	 */
	static List<String> mismatches(Path defaults, Path shipped, Map<String, Integer> limits) {
		List<String> mismatches = new ArrayList<>();
		Map<String, String> declared = texts(defaults);
		Map<String, Catalog.Entry> originals = messages(YuiTexts.DEFAULT_LOCALE, declared, mismatches);
		lengths(YuiTexts.DEFAULT_LOCALE, declared, limits, mismatches);

		for (Path folder : locales(shipped)) {
			String locale = folder.getFileName().toString();
			Map<String, String> texts = texts(folder);
			Map<String, Catalog.Entry> messages = messages(locale, texts, mismatches);

			keys(locale, declared.keySet(), texts.keySet(), mismatches);
			values(locale, originals, messages, mismatches);
			pluralForms(locale, messages, mismatches);
			lengths(locale, texts, limits, mismatches);
		}

		return mismatches.stream().sorted().toList();
	}

	// The texts that are valid messages, by key; the others are mismatches.
	private static Map<String, Catalog.Entry> messages(String locale, Map<String, String> texts, List<String> mismatches) {
		Map<String, Catalog.Entry> messages = new TreeMap<>();
		texts.forEach((key, text) -> {
			try {
				messages.put(key, new Catalog.Entry(key, Locale.forLanguageTag(locale), text, SYNTAX.parse(text), locale, null));
			} catch (SyntaxException exception) {
				mismatches.add(locale + " " + key + ": is no valid message: " + exception.getMessage());
			}
		});

		return messages;
	}

	private static void keys(String locale, Set<String> declared, Set<String> written, List<String> mismatches) {
		declared.stream()
				.filter(key -> !written.contains(key))
				.forEach(key -> mismatches.add(locale + " " + key + ": missing"));
		written.stream()
				.filter(key -> !declared.contains(key))
				.forEach(key -> mismatches.add(locale + " " + key + ": no such text is declared"));
	}

	private static void values(String locale, Map<String, Catalog.Entry> originals, Map<String, Catalog.Entry> messages, List<String> mismatches) {
		messages.forEach((key, entry) -> {
			Catalog.Entry original = originals.get(key);
			if (original == null) return;

			Set<String> allowed = original.message().arguments();
			entry.message().arguments().stream()
					.filter(argument -> !allowed.contains(argument))
					.forEach(argument -> mismatches.add(locale + " " + key + ": inserts {" + argument + "}, which its default does not"));
		});
	}

	private static void pluralForms(String locale, Map<String, Catalog.Entry> messages, List<String> mismatches) {
		Locale language = Locale.forLanguageTag(locale);
		Catalog catalog = new Catalog(0, language, Map.of(language, messages), List.of());

		PLURAL_FORMS.check(catalog).forEach(issue -> mismatches.add(locale + " " + issue.getKey() + ": " + issue.getDetail()));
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
