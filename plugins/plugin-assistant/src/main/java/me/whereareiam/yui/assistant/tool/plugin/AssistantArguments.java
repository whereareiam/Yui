package me.whereareiam.yui.assistant.tool.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.yui.assistant.api.model.ToolArguments;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The model's arguments as a plugin's tool reads them: Parley's, which answer a mistake to the model.
 */
@RequiredArgsConstructor
final class AssistantArguments implements ToolArguments {
	private final @NotNull Tool.Arguments arguments;

	@Override
	public @NotNull String text(@NotNull String name) {
		return arguments.text(name);
	}

	@Override
	public @NotNull Optional<String> optionalText(@NotNull String name) {
		return arguments.optionalText(name);
	}

	@Override
	public int whole(@NotNull String name) {
		return arguments.whole(name);
	}

	@Override
	public @NotNull OptionalInt optionalWhole(@NotNull String name) {
		return arguments.optionalWhole(name);
	}

	@Override
	public @NotNull List<String> texts(@NotNull String name) {
		return arguments.texts(name);
	}
}
