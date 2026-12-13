package me.whereareiam.yui.assistant.behaviour;

import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * For a message a chat agent only listens to, not one that addressed it: it may stay silent, answering with only
 * {@link Instructions#SKIP}, when the message is not meant for it. A message that addressed the agent, by a mention, a
 * reply or its triggers, is always answered, so it is not told this.
 */
public final class ListeningFeature implements AgentFeature {
	/**
	 * What the agent is told for a message it listens to.
	 */
	static final String LISTENING = "You also read messages in this chat that may not be meant for you. When the last message "
			+ "is not meant for you and needs no answer from you, answer with only " + Instructions.SKIP + ".";

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		return new Contribution(List.of(LISTENING), List.of());
	}
}
