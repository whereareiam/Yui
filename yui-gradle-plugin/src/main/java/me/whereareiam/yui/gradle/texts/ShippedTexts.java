package me.whereareiam.yui.gradle.texts;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.semantica.catalog.Catalog;
import me.whereareiam.semantica.common.check.ArgumentCheck;
import me.whereareiam.semantica.common.check.PluralFormCheck;
import me.whereareiam.semantica.exception.SyntaxException;
import me.whereareiam.semantica.issue.Check;
import me.whereareiam.semantica.source.Source;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Compares the locales shipped beside the defaults with the defaults, key by key: every locale holds every key and no
 * other, each text is a valid message, inserts no value its default does not have and every value its default always
 * shows, and has every plural form its language needs. A text whose key a limit names, the defaults' too, is at most
 * that long. Semantica parses the texts and checks their values and plurals, as when Yui starts. A locale folder is read
 * as Semantica reads one: the path of a file is the prefix of its keys; JSON and YAML alike, a list of strings being one
 * text of several lines.
 */
final class ShippedTexts {
	private static final Syntax SYNTAX = new IcuSyntax();
	private static final List<Check> CHECKS = List.of(new ArgumentCheck(), new PluralFormCheck());
	// JSON is read as YAML, which it is a part of.
	private static final Configura FILES = Configura.builder().format(Format.YAML).build();
	private static final Locale DEFAULT = Locale.forLanguageTag(YuiTexts.DEFAULT_LOCALE);

	private ShippedTexts() {
	}

	/**
	 * @param defaults the folder that holds the defaults' locale
	 * @param shipped  the folder that holds the shipped locales, each a folder or a file
	 * @param limits   the most characters of a text, by a pattern its whole key matches
	 * @return each mismatch, as {@code <locale> <key>: <what>}, sorted
	 */
	static List<String> mismatches(Path defaults, Path shipped, Map<String, Integer> limits) {
		List<String> mismatches = new ArrayList<>();
		Map<String, String> declared = read(defaults, mismatches).getOrDefault(DEFAULT, Map.of());
		Map<String, Catalog.Entry> originals = messages(YuiTexts.DEFAULT_LOCALE, declared, mismatches);
		lengths(YuiTexts.DEFAULT_LOCALE, declared, limits, mismatches);

		read(shipped, mismatches).forEach((language, texts) -> {
			if (language.equals(DEFAULT)) return;

			String locale = language.toLanguageTag();
			Map<String, Catalog.Entry> messages = messages(locale, texts, mismatches);

			keys(locale, declared.keySet(), texts.keySet(), mismatches);
			issues(locale, originals, messages, mismatches);
			lengths(locale, texts, limits, mismatches);
		});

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

	// What Semantica finds in a locale beside the defaults; the defaults themselves are the processor's to check.
	private static void issues(String locale, Map<String, Catalog.Entry> originals, Map<String, Catalog.Entry> messages, List<String> mismatches) {
		Locale language = Locale.forLanguageTag(locale);
		Catalog catalog = new Catalog(0, DEFAULT, Map.of(DEFAULT, originals, language, messages), List.of());

		CHECKS.stream()
				.flatMap(check -> check.check(catalog).stream())
				.filter(issue -> language.equals(issue.getLocale()))
				.forEach(issue -> mismatches.add(locale + " " + issue.getKey() + ": " + issue.getDetail()));
	}

	private static void lengths(String locale, Map<String, String> texts, Map<String, Integer> limits, List<String> mismatches) {
		texts.forEach((key, text) -> limits.forEach((pattern, most) -> {
			if (key.matches(pattern) && text.length() > most)
				mismatches.add(locale + " " + key + ": is " + text.length() + " characters long, at most " + most + " fit");
		}));
	}

	// The texts of each locale the folder holds, by key; what Semantica could not read is a mismatch.
	private static Map<Locale, Map<String, String>> read(Path folder, List<String> mismatches) {
		Source.Content content;
		try {
			content = FileSource.of(folder, FILES).load();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}

		content.getIssues().forEach(issue -> mismatches.add(issue.getOrigin() + ": " + issue.getDetail()));
		Map<Locale, Map<String, String>> texts = new HashMap<>();
		content.getEntries().forEach((locale, entries) -> {
			Map<String, String> written = new TreeMap<>();
			entries.forEach((key, entry) -> written.put(key, entry.text()));
			texts.put(locale, written);
		});

		return texts;
	}
}
