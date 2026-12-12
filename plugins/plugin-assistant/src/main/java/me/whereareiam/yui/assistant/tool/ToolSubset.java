package me.whereareiam.yui.assistant.tool;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.parley.model.feature.Tool;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;

/**
 * A feature with only the tools an agent may call, such as {@code roll} without {@code pick}.
 */
@RequiredArgsConstructor
public final class ToolSubset implements AgentFeature {
	private final @NotNull AgentFeature feature;
	private final @NotNull Set<String> names;

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		Contribution contribution = feature.contribute(exchange);
		List<Tool> tools = contribution.getTools().stream().filter(tool -> names.contains(tool.getSpecification().name())).toList();

		return new Contribution(contribution.getInstructions(), tools);
	}
}
