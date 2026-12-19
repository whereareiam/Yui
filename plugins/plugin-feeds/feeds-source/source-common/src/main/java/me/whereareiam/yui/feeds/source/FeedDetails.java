package me.whereareiam.yui.feeds.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * What a service sent, as an event's details: each value by its dotted path ({@code issue.milestone.title}). The values
 * of a list are one text, joined with {@code , }, and so are those of a list of objects at each path
 * ({@code issue.labels.name}: {@code bug, forms}). A key that could not be a placeholder's name, and an empty value, are
 * left out.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FeedDetails {
	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final Pattern KEY = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
	private static final String JOINT = ", ";

	/**
	 * @param json what the service sent, as JSON
	 * @return its details; none when it is no JSON object
	 */
	public static @NotNull Map<String, String> of(byte @NotNull [] json) {
		try {
			return of(MAPPER.readTree(json));
		} catch (IOException malformed) {
			return Map.of();
		}
	}

	/**
	 * @param tree what the service sent
	 * @return its details
	 */
	public static @NotNull Map<String, String> of(@NotNull JsonNode tree) {
		Map<String, String> details = new LinkedHashMap<>();
		collect("", tree, details);

		return details;
	}

	private static void collect(String path, JsonNode node, Map<String, String> details) {
		if (node.isObject()) {
			node.properties().forEach(entry -> {
				if (KEY.matcher(entry.getKey()).matches()) collect(join(path, entry.getKey()), entry.getValue(), details);
			});
			return;
		}

		if (node.isArray()) {
			node.forEach(item -> collect(path, item, details));
			return;
		}

		String value = node.isNull() ? "" : node.asText();
		if (path.isEmpty() || value.isEmpty()) return;

		details.merge(path, value, (first, next) -> first + JOINT + next);
	}

	private static String join(String path, String key) {
		return path.isEmpty() ? key : path + "." + key;
	}
}
