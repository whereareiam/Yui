package me.whereareiam.yui.common.action;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import me.whereareiam.configura.Configura;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reads a button's {@code with:} into the type its action takes, with the mapper Yui reads its configuration with, so
 * the input knows Yui's value types. A field the type does not have is refused, like a wrong value, with its path.
 */
@Component
public class ActionInputs {
	private final @NotNull ObjectMapper mapper;

	public ActionInputs(@NotNull Configura configura) {
		this.mapper = configura.mapper().copy().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
	}

	/**
	 * @param place  where the button is written
	 * @param action its action
	 * @param with   its input as written
	 * @param <I>    the type of the action's input
	 * @return the input, {@code null} for an action that takes none
	 * @throws IllegalArgumentException when the input does not fit, naming the place and the path
	 */
	<I> @Nullable I read(@NotNull String place, @NotNull ActionRegistry.Offered<I> action, @NotNull Map<String, Object> with) {
		if (!action.takesInput()) {
			if (with.isEmpty()) return null;
			throw new IllegalArgumentException(place + ".with: " + action.qualified() + " takes no input");
		}

		try {
			return mapper.convertValue(with, action.getInput());
		} catch (IllegalArgumentException problem) {
			if (!(problem.getCause() instanceof JsonMappingException mapping)) throw problem;

			throw new IllegalArgumentException(place + ".with" + path(mapping) + ": " + mapping.getOriginalMessage(), problem);
		}
	}

	private static String path(JsonMappingException mapping) {
		StringBuilder path = new StringBuilder();
		for (JsonMappingException.Reference reference : mapping.getPath()) {
			if (reference.getFieldName() != null) path.append('.').append(reference.getFieldName());
			else path.append('[').append(reference.getIndex()).append(']');
		}

		return path.toString();
	}
}
