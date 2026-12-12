package me.whereareiam.yui.assistant.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/commands.yml}: the texts of {@code /assistant}.
 */
@Messages("assistant.commands")
public interface CommandMessages {
	@NotNull AssistantSync assistantSync();

	interface AssistantSync {
		@Default("Fill an agent's knowledge anew from its sources")
		@NotNull Message description();

		@Default("/assistant sync helper")
		@NotNull Message example();

		@NotNull Variables variables();

		@Default("Filling the knowledge of {agent}…")
		@NotNull Message filling(@NotNull String agent);

		@Default("The knowledge of {agent} was filled anew.")
		@NotNull Message filled(@NotNull String agent);

		@Default("The knowledge of {agent} could not be filled: {reason}")
		@NotNull Message failed(@NotNull String agent, @NotNull String reason);

		@Default("There is no agent {agent} with knowledge.")
		@NotNull Message unknown(@NotNull String agent);
	}

	interface Variables {
		@Default("The agent whose knowledge is filled, by its name in agents.yml")
		@NotNull Message agent();
	}
}
