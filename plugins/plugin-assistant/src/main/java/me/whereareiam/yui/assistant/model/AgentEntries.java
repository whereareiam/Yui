package me.whereareiam.yui.assistant.model;

import lombok.Getter;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The agents of the files in {@code agents/}, by name, in the order of the files' paths and then of each file. A name
 * is a {@link me.whereareiam.yui.api.config.ConfigId}, taken once across the files, since it names the agent's folders
 * in {@code notes/} and {@code sandbox/}; Yui's reader checks both as it reads the folder.
 */
@Getter
public class AgentEntries {
	private final @NotNull Map<String, AgentEntry> agents;

	/**
	 * @param files each file's agents by name, by the file's path inside {@code agents/}
	 */
	public AgentEntries(@NotNull Map<String, Map<String, AgentEntry>> files) {
		Map<String, AgentEntry> all = new LinkedHashMap<>();
		files.values().forEach(all::putAll);

		this.agents = Collections.unmodifiableMap(new LinkedHashMap<>(all));
	}
}
