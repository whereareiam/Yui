package me.whereareiam.yui.assistant.behaviour;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.assistant.type.Attention;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tells an agent when it may stay silent, answering with only {@link Instructions#SKIP}: on a message it only overheard,
 * when a chat agent's is not meant for it or a help agent's does not ask for help with its topics; and on one that
 * names it, when no judge told whether it is said to it. A message about one of its commands it joins with a line on that
 * command. A message meant for the agent is always answered, so then it is told nothing.
 */
@RequiredArgsConstructor
public final class AttentionFeature implements AgentFeature {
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

	/**
	 * What an agent is told for a message about it that was judged to be about one of its commands. It is not offered to stay
	 * silent: the judge decided that, and a small model that is offered it takes it.
	 */
	static final String DISCUSSED = """
			The people here are talking about you, not to you, and about what this command of yours does:
			%s
			Join in with one short line, in the language of the last message, that names this command and says what it does, such \
			as "Yes! With `/language` you change yours!" Name no other command, write nothing else, and do not only react.""";

	/**
	 * What an agent is told for a message that names it, when no judge told whether it is said to it. The examples matter: told
	 * the same in a rule alone, a small model stays silent on its own commands, or chats about itself.
	 */
	static final String NAMED = """
			The last message names you. When it is said to you, or asks for help with your topics, answer it as always, and the \
			rest of this does not matter. When it only speaks about you, you join in only to tell in one short line what one of your \
			commands does, when that is what the talk is about; to everything else about you, you answer with only %1$s.
			For example:
			- "Yui can do /help now" -> "Yes! `/help` shows all my commands."
			- "how do I change my language? Yui has something for it" -> "`/language` changes it!"
			- "I restarted Yui", "Yui was funny yesterday", "you can host Yui yourself", "who made Yui?" -> \
			%1$s""".formatted(Instructions.SKIP);

	private final @NotNull AgentMode mode;
	private final @NotNull Attention attention;
	private final @Nullable String command;

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		List<String> told = switch (attention) {
			case ADDRESSED -> List.of();
			case NAMED -> List.of(NAMED);
			case DISCUSSED -> List.of(DISCUSSED.formatted(command));
			case OVERHEARD -> List.of(mode == AgentMode.HELP ? REQUESTS : LISTENING);
		};

		return new Contribution(told, List.of());
	}
}
