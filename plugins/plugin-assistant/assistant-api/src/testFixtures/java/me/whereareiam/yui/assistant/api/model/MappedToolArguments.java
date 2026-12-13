package me.whereareiam.yui.assistant.api.model;

import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * {@link ToolArguments} without Assistant, for the tests of plugins' tools: the model's arguments as a map, a missing
 * or mistyped one answered as Assistant answers it, with a {@link ToolMistakeException}.
 *
 * <pre>{@code
 * tool.run(new ToolCall(context, new MappedToolArguments(Map.of("group", "games", "add", List.of("chess")))));
 * }</pre>
 */
public final class MappedToolArguments implements ToolArguments {
	private final Map<String, Object> arguments;

	/**
	 * @param arguments the arguments by name: a {@code String}, an {@code Integer} or a {@code List} of texts
	 */
	public MappedToolArguments(@NotNull Map<String, ?> arguments) {
		this.arguments = Map.copyOf(arguments);
	}

	@Override
	public @NotNull String text(@NotNull String name) {
		return optionalText(name).orElseThrow(() -> missing(name));
	}

	@Override
	public @NotNull Optional<String> optionalText(@NotNull String name) {
		return Optional.ofNullable(of(name, String.class));
	}

	@Override
	public int whole(@NotNull String name) {
		return optionalWhole(name).orElseThrow(() -> missing(name));
	}

	@Override
	public @NotNull OptionalInt optionalWhole(@NotNull String name) {
		Integer value = of(name, Integer.class);

		return value == null ? OptionalInt.empty() : OptionalInt.of(value);
	}

	@Override
	public @NotNull List<String> texts(@NotNull String name) {
		List<?> value = of(name, List.class);
		if (value == null) throw missing(name);
		if (!value.stream().allMatch(String.class::isInstance)) throw mistyped(name);

		return value.stream().map(String.class::cast).toList();
	}

	private <T> @Nullable T of(String name, Class<T> kind) {
		Object value = arguments.get(name);
		if (value != null && !kind.isInstance(value)) throw mistyped(name);

		return kind.cast(value);
	}

	private static ToolMistakeException mistyped(String name) {
		return new ToolMistakeException(name + " is not of the kind it takes.");
	}

	private static ToolMistakeException missing(String name) {
		return new ToolMistakeException(name + " is missing.");
	}
}
