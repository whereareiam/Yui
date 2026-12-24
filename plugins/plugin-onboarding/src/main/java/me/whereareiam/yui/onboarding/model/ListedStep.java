package me.whereareiam.yui.onboarding.model;

import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.ObjectCodec;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.TextNode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

/**
 * A step in a group of {@code steps}: its id, or its id with the settings the step's plugin reads.
 *
 * <pre>{@code
 * steps:
 *   - interests
 *   - links: { accounts: [identica:lantern] }
 * }</pre>
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonDeserialize(using = ListedStep.Reader.class)
public final class ListedStep {
	@Getter
	private final @NotNull String id;
	private final @Nullable JsonNode settings;
	private final @Nullable ObjectCodec codec;

	/**
	 * @param id a step's id
	 * @return the step without settings
	 */
	public static @NotNull ListedStep of(@NotNull String id) {
		return new ListedStep(id, null, null);
	}

	/**
	 * @param type what the step's plugin reads its settings as
	 * @return the settings; empty when the step is listed without
	 * @throws IllegalArgumentException when they do not fit the type
	 */
	public <T> @NotNull Optional<T> settings(@NotNull Class<T> type) {
		if (settings == null || codec == null) return Optional.empty();

		try {
			return Optional.of(codec.treeToValue(settings, type));
		} catch (IOException exception) {
			throw new IllegalArgumentException("the settings of the step " + id + " do not fit: " + exception.getMessage(), exception);
		}
	}

	// As it is written in the file, which is how Yui lays a file over the defaults.
	@JsonValue
	private JsonNode written() {
		return settings == null ? TextNode.valueOf(id) : JsonNodeFactory.instance.objectNode().set(id, settings);
	}

	/**
	 * Reads a step as its id, or as a map of its id to its settings.
	 */
	static final class Reader extends StdDeserializer<ListedStep> {
		Reader() {
			super(ListedStep.class);
		}

		@Override
		public ListedStep deserialize(JsonParser parser, DeserializationContext context) throws IOException {
			JsonNode node = parser.readValueAsTree();
			if (node.isTextual()) return ListedStep.of(node.asText());
			if (!node.isObject() || node.size() != 1) throw context.weirdStringException(node.toString(), ListedStep.class,
					"write a step's id, or its id with its settings");

			Map.Entry<String, JsonNode> step = node.properties().iterator().next();

			return new ListedStep(step.getKey(), step.getValue().isNull() ? null : step.getValue(), parser.getCodec());
		}
	}
}
