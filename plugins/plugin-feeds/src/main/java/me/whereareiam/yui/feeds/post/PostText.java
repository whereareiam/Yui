package me.whereareiam.yui.feeds.post;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text as a post shows it: shortened to fit, and a subject's own words, written in Markdown or HTML, as a short plain
 * excerpt. Headings become {@code Heading: value} pairs, so that an issue form's fields read as one line.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class PostText {
	private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
	private static final Pattern IMAGE = Pattern.compile("!\\[[^]]*]\\([^)]*\\)");
	private static final Pattern BREAK = Pattern.compile("(?i)<br\\s*/?>|</(p|div|li|h[1-6]|tr|blockquote)>");
	private static final Pattern TAG = Pattern.compile("<[^>]+>");
	private static final Pattern LINK = Pattern.compile("\\[([^]]*)]\\([^)]*\\)");
	private static final Pattern FENCE = Pattern.compile("(?m)^\\s*(```|~~~).*$");
	private static final Pattern EMPHASIS = Pattern.compile("\\*\\*|__|~~");
	private static final Pattern HEADING = Pattern.compile("^#{1,6}\\s+(.*?)\\s*#*$");
	private static final Pattern SPACE = Pattern.compile("[ \\t\\u00A0]+");
	private static final String NO_RESPONSE = "_No response_";
	private static final String JOINT = " · ";

	/**
	 * @param text a text
	 * @param most the most characters it may have
	 * @return the text, cut at the last space before the limit and ended with {@code …} when it is longer
	 */
	static @NotNull String shorten(@NotNull String text, int most) {
		if (text.length() <= most) return text;

		String cut = text.substring(0, most - 1);
		int space = cut.lastIndexOf(' ');

		return (space > most / 2 ? cut.substring(0, space) : cut) + "…";
	}

	/**
	 * A subject's own words as a plain excerpt: without HTML, images or Markdown's marks, its headings as
	 * {@code Heading: value} pairs joined with {@code ·}, without blank lines, and shortened at a word.
	 *
	 * @param text what the subject says, in Markdown or HTML
	 * @param most the most characters the excerpt may have
	 * @return the excerpt; empty when nothing of it is left
	 */
	static @NotNull String excerpt(@NotNull String text, int most) {
		String plain = BREAK.matcher(IMAGE.matcher(COMMENT.matcher(text).replaceAll("")).replaceAll("")).replaceAll("\n");
		plain = unescape(TAG.matcher(plain).replaceAll(""));
		plain = EMPHASIS.matcher(FENCE.matcher(LINK.matcher(plain).replaceAll("$1")).replaceAll("")).replaceAll("");

		return shorten(String.join("\n", sections(plain)), most);
	}

	// The lines before the first heading, then each heading with its lines as one pair; blank lines and fields left
	// without an answer are dropped.
	private static List<String> sections(String text) {
		List<String> lines = new ArrayList<>();
		List<String> pairs = new ArrayList<>();
		String heading = null;
		List<String> value = new ArrayList<>();
		for (String raw : text.split("\\R")) {
			String line = SPACE.matcher(raw).replaceAll(" ").strip();
			Matcher matched = HEADING.matcher(line);
			if (matched.matches()) {
				pair(heading, value, pairs);
				heading = matched.group(1);
				value = new ArrayList<>();
				continue;
			}

			if (!line.isEmpty()) (heading == null ? lines : value).add(line);
		}

		pair(heading, value, pairs);
		if (!pairs.isEmpty()) lines.add(String.join(JOINT, pairs));

		return lines;
	}

	private static void pair(String heading, List<String> value, List<String> pairs) {
		String joined = String.join(" ", value);
		if (heading == null || joined.isEmpty() || joined.equals(NO_RESPONSE)) return;

		pairs.add(heading + ": " + joined);
	}

	private static String unescape(String text) {
		return text.replace("&nbsp;", " ")
				.replace("&lt;", "<")
				.replace("&gt;", ">")
				.replace("&quot;", "\"")
				.replace("&#39;", "'")
				.replace("&amp;", "&");
	}
}
