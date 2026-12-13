package me.whereareiam.yui.assistant.tool.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.exception.ToolArgumentException;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import me.whereareiam.yui.assistant.api.model.ToolCall;
import me.whereareiam.yui.assistant.api.model.ToolContext;
import me.whereareiam.yui.assistant.api.model.ToolParameter;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The tools plugins offer, of those an agent may call, for one message. A tool no plugin offers right now is left out.
 * The model knows each by its id with an underscore for the colon, {@code tickets_open} for {@code tickets:open}, so two
 * plugins' tools of one name never clash.
 */
@RequiredArgsConstructor
public final class PluginToolsFeature implements AgentFeature {
	private final @NotNull List<String> ids;
	private final @NotNull PluginCollection<AssistantTool> offered;
	private final @NotNull ToolContext context;

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		List<Tool> tools = ids.stream()
				.flatMap(id -> PluginTools.find(offered, id).map(tool -> tool(id, tool)).stream())
				.toList();

		return new Contribution(List.of(), tools);
	}

	private Tool tool(String id, AssistantTool tool) {
		Tool.Builder builder = Tool.named(id.replace(':', '_')).describedAs(tool.description());
		for (ToolParameter parameter : tool.parameters()) parameter(builder, parameter);

		return builder.action(arguments -> {
			try {
				return tool.run(new ToolCall(context, new AssistantArguments(arguments)));
			} catch (ToolMistakeException mistake) {
				throw new ToolArgumentException(mistake.getMessage());
			}
		});
	}

	private static void parameter(Tool.Builder builder, ToolParameter parameter) {
		switch (parameter.getKind()) {
			case TEXT -> {
				if (parameter.isRequired()) builder.text(parameter.getName(), parameter.getDescription());
				else builder.optionalText(parameter.getName(), parameter.getDescription());
			}
			case WHOLE -> {
				if (parameter.isRequired()) builder.whole(parameter.getName(), parameter.getDescription());
				else builder.optionalWhole(parameter.getName(), parameter.getDescription());
			}
			case TEXTS -> builder.texts(parameter.getName(), parameter.getDescription());
		}
	}
}
