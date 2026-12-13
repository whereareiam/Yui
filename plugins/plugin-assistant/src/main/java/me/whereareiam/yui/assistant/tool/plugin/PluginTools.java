package me.whereareiam.yui.assistant.tool.plugin;

import me.whereareiam.yui.api.plugin.collection.CollectedBean;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.assistant.api.AssistantTool;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Optional;

/**
 * The tools that plugins depending on {@code assistant} bring as {@link AssistantTool} beans, which Yui collects as they
 * start and takes away as they stop. Agents know each as {@code <plugin id>:<name>}.
 */
@Configuration
public class PluginTools {
	/**
	 * @return the collection Yui fills with the dependents' tools
	 */
	@Bean
	public PluginCollection<AssistantTool> assistantTools() {
		return new PluginCollection<>(AssistantTool.class);
	}

	/**
	 * A tool a running plugin brings.
	 *
	 * @param tools the collected tools
	 * @param id    the tool's id, {@code <plugin id>:<name>}
	 * @return the tool, or empty while no running plugin brings it
	 * @throws IllegalStateException when one plugin brings two tools of that name
	 */
	public static @NotNull Optional<AssistantTool> find(@NotNull PluginCollection<AssistantTool> tools, @NotNull String id) {
		List<AssistantTool> found = tools.all().stream()
				.filter(tool -> id.equals(tool.getPlugin() + ":" + tool.getBean().name()))
				.map(CollectedBean::getBean)
				.toList();
		if (found.size() > 1) throw new IllegalStateException("The plugin of " + id + " brings two tools of that name");

		return found.stream().findFirst();
	}
}
