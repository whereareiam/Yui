package me.whereareiam.yui.feeds.source;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.MissingNode;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.Optional;

/**
 * Reads what a service sends as JSON into a source's model of it: its keys in snake case, and those the model leaves
 * out ignored, since a service adds keys at any time. A key that is {@code null} reads like one that is not there: the
 * model keeps its default, such as the conclusion of a workflow that still runs.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FeedJson {
	private static final ObjectMapper MAPPER = JsonMapper.builder()
			.propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
			.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
			.defaultSetterInfo(JsonSetter.Value.forValueNulls(Nulls.SKIP))
			.build();

	/**
	 * @param body  the JSON
	 * @param model the class it is read into
	 * @return the model, or empty when the body is no JSON of its shape
	 */
	public static <T> @NotNull Optional<T> read(byte @NotNull [] body, @NotNull Class<T> model) {
		try {
			return Optional.of(MAPPER.readValue(body, model));
		} catch (IOException malformed) {
			return Optional.empty();
		}
	}

	/**
	 * @param body the JSON
	 * @return its tree, to read beside its model, such as for its {@link FeedDetails}; a missing node when it is no JSON
	 */
	public static @NotNull JsonNode tree(byte @NotNull [] body) {
		try {
			return MAPPER.readTree(body);
		} catch (IOException malformed) {
			return MissingNode.getInstance();
		}
	}
}
