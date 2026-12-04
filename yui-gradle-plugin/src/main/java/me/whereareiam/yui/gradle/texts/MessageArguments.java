package me.whereareiam.yui.gradle.texts;

import java.util.Set;
import java.util.TreeSet;

/**
 * The names of the values a message inserts, read from Semantica's syntax: {@code {name}}, {@code {name, number}} and
 * the branches of {@code {name, plural, one {...} other {...}}} or {@code select}, whose words are text and whose own
 * {@code {...}} are read again. An apostrophe before a brace or another apostrophe opens a quoted part, which is text,
 * as in ICU's message format; any other apostrophe ({@code don't}) is text itself.
 */
final class MessageArguments {
	private static final Set<String> BRANCHED = Set.of("plural", "select", "selectordinal");

	private final String text;
	private final Set<String> names = new TreeSet<>();
	private int at;

	private MessageArguments(String text) {
		this.text = text;
	}

	/**
	 * @param message a message as written
	 * @return the names of the values it inserts
	 */
	static Set<String> of(String message) {
		MessageArguments arguments = new MessageArguments(message);
		arguments.message(false);

		return arguments.names;
	}

	// Text up to the end, or up to the closing brace of a branch.
	private void message(boolean branch) {
		while (at < text.length()) {
			char next = text.charAt(at);
			if (next == '\'' && quotes()) skipQuoted();
			else if (next == '{') argument();
			else if (next == '}' && branch) return;
			else at++;
		}
	}

	private void argument() {
		at++;
		String name = until(",}").trim();
		names.add(name);
		if (at >= text.length() || text.charAt(at++) == '}') return;

		String kind = until(",}").trim();
		if (at < text.length() && text.charAt(at) == ',' && BRANCHED.contains(kind)) {
			at++;
			branches();
			return;
		}

		skipTo('}');
	}

	// selector {message} pairs, up to the argument's closing brace.
	private void branches() {
		while (at < text.length()) {
			char next = text.charAt(at);
			if (next == '}') {
				at++;
				return;
			}
			if (next == '{') {
				at++;
				message(true);
				at++;
			} else at++;
		}
	}

	private String until(String stops) {
		int start = at;
		while (at < text.length() && stops.indexOf(text.charAt(at)) < 0) at++;

		return text.substring(start, at);
	}

	private void skipTo(char close) {
		int depth = 0;
		while (at < text.length()) {
			char next = text.charAt(at++);
			if (next == '{') depth++;
			else if (next == close && depth-- == 0) return;
		}
	}

	private boolean quotes() {
		return at + 1 < text.length() && "{}'".indexOf(text.charAt(at + 1)) >= 0;
	}

	private void skipQuoted() {
		int end = text.indexOf('\'', at + 1);
		at = end < 0 ? text.length() : end + 1;
	}
}
