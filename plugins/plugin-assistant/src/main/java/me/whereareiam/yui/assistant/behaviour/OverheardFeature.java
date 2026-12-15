package me.whereareiam.yui.assistant.behaviour;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * For a message an agent only overheard, one that did not trigger it: it may stay silent, answering with only
 * {@link Instructions#SKIP}, when a chat agent's message is not meant for it, or a help agent's message does not ask for
 * help with its topics. A message that triggered the agent, by a mention, a reply or its triggers, is always answered,
 * so it is not told this.
 */
@RequiredArgsConstructor
public final class OverheardFeature implements AgentFeature {
	/**
	 * What a chat agent is told for a message it listens to.
	 */
	static final String LISTENING = "You also read messages in this chat that may not be meant for you. When the last message "
			+ "is not meant for you and needs no answer from you, answer with only " + Instructions.SKIP + ".";

	/**
	 * What a help agent is told for a message that did not trigger it.
	 */
	static final String REQUESTS = "You also read messages in your channels that may not ask you for help: chat, thanks, or "
			+ "remarks to someone else. When the last message does not ask for help with your topics, answer with only "
			+ Instructions.SKIP + ".";

	private final @NotNull AgentMode mode;

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		String told = switch (mode) {
			case HELP -> REQUESTS;
			case CHAT -> LISTENING;
		};

		return new Contribution(List.of(told), List.of());
	}
}
