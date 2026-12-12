package me.whereareiam.yui.assistant.tool;

import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.api.AssistantTools;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The tools plugins offer Assistant's agents, by {@code <owner>:<name>}. Plugins that depend on {@code assistant}
 * receive it as {@link AssistantTools}.
 */
@Component
public class DefaultAssistantTools implements AssistantTools {
	private final Map<String, AssistantTool> tools = new ConcurrentHashMap<>();

	@Override
	public @NotNull AutoCloseable register(@NotNull String owner, @NotNull AssistantTool tool) {
		String id = owner + ":" + tool.name();
		if (tools.putIfAbsent(id, tool) != null) throw new IllegalStateException("The tool " + id + " is offered twice");

		return () -> tools.remove(id, tool);
	}

	/**
	 * A tool plugins offer.
	 *
	 * @param id the tool's id, {@code <owner>:<name>}
	 * @return the tool, or empty while no plugin offers it
	 */
	public @NotNull Optional<AssistantTool> tool(@NotNull String id) {
		return Optional.ofNullable(tools.get(id));
	}
}
