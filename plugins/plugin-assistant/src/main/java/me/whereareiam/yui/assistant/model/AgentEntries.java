package me.whereareiam.yui.assistant.model;

import lombok.Getter;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * {@code agents.yml}: the agents by name. A name is made of lower-case letters, digits and {@code -}, since it names
 * the agent's folders in {@code notes/} and {@code sandbox/}.
 */
@Getter
public class AgentEntries {
	private static final Pattern NAME = Pattern.compile("[a-z0-9][a-z0-9-]*");

	private final @NotNull Map<String, AgentEntry> agents;

	/**
	 * @param agents the agents by name
	 * @throws IllegalArgumentException when a name is not of the allowed letters
	 */
	public AgentEntries(@NotNull Map<String, AgentEntry> agents) {
		agents.keySet().forEach(name -> {
			if (!NAME.matcher(name).matches())
				throw new IllegalArgumentException("The agent " + name + " of agents.yml may hold only lower-case letters, digits and -");
		});

		this.agents = Map.copyOf(agents);
	}
}
