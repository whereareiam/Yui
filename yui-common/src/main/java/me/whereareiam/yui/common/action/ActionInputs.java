package me.whereareiam.yui.common.action;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a control's {@code with:} into the type its action takes, with the mapper Yui reads its configuration with, so
 * the input knows Yui's value types; a menu's input holds the chosen values beside it, a picker's the picked ids. A
 * field the type does not have is refused, like a wrong value, with its path.
 */
@Component
public class ActionInputs {
	/**
	 * What stands in for a picked id when a picker is checked, before anyone picked.
	 */
	private static final String SAMPLE_ID = "0";

	private final @NotNull ObjectMapper mapper;

	public ActionInputs(@NotNull Configura configura) {
		this.mapper = configura.mapper().copy().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
	}

	/**
	 * @param place  where the control is written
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

	/**
	 * Reads a menu's input with each of its options, so an option whose value the action does not take is refused when
	 * the menu is bound.
	 *
	 * @param place  where the menu is written
	 * @param action its action
	 * @param menu   the menu
	 * @throws IllegalArgumentException when it has no options or too many, takes more than it has, its {@code with:}
	 *                                  holds the field its options fill, or an option's input does not fit, naming the
	 *                                  place and the option
	 */
	void read(@NotNull String place, @NotNull ActionRegistry.Offered<?> action, @NotNull ActionMenu menu) {
		List<ActionMenu.Option> options = menu.getOptions();
		if (options.isEmpty() || options.size() > ActionMenu.MAX_OPTIONS)
			throw new IllegalArgumentException(place + ".options: a menu holds 1 to " + ActionMenu.MAX_OPTIONS + " options");

		range(place, menu.getMin(), menu.getMax(), options.size());
		filled(place, menu.getWith(), menu.getInput());
		for (int index = 0; index < options.size(); index++) {
			String value = options.get(index).getValue();
			read(place + ".options[" + index + "]", action, with(menu.getWith(), menu.getInput(), menu.getMax(), List.of(value)));
		}
	}

	/**
	 * Reads a picker's input with an id standing in for the picked ones, so a field the action does not have, or one
	 * that takes no id, is refused when the picker is bound.
	 *
	 * @param place  where the picker is written
	 * @param action its action
	 * @param picker the picker
	 * @throws IllegalArgumentException when it offers nothing, takes a number it cannot, its {@code with:} holds the
	 *                                  field it fills, or its input does not fit, naming the place
	 */
	void read(@NotNull String place, @NotNull ActionRegistry.Offered<?> action, @NotNull ActionPicker picker) {
		if (picker.getTargets().isEmpty())
			throw new IllegalArgumentException(place + ".targets: a picker offers members, roles or channels");

		range(place, picker.getMin(), picker.getMax(), ActionPicker.MAX_VALUES);
		filled(place, picker.getWith(), picker.getInput());
		read(place, action, with(picker.getWith(), picker.getInput(), picker.getMax(), List.of(SAMPLE_ID)));
	}

	/**
	 * @param with   a control's input as written
	 * @param field  the field the chosen values fill
	 * @param max    how many the control takes at most
	 * @param chosen the chosen values
	 * @return the input with the chosen value under the field, or the list of them for a control that takes more than one
	 */
	static @NotNull Map<String, Object> with(
			@NotNull Map<String, Object> with,
			@NotNull String field,
			int max,
			@NotNull List<String> chosen
	) {
		Map<String, Object> input = new LinkedHashMap<>(with);
		input.put(field, max == 1 ? chosen.getFirst() : List.copyOf(chosen));

		return input;
	}

	private static void range(String place, int min, int max, int most) {
		if (min < 1 || max < min || max > most)
			throw new IllegalArgumentException(place + ".max: it takes " + min + " to " + max + ", where 1 <= min <= max <= " + most);
	}

	private static void filled(String place, Map<String, Object> with, String field) {
		if (with.containsKey(field)) throw new IllegalArgumentException(place + ".with." + field + ": the chosen values give it");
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
