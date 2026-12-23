package me.whereareiam.yui.assistant.agent.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A judge of {@code settings.yml} that decides, for a message that did not trigger an agent, whether the agent answers
 * it: a chat agent's {@code listen-judge}, while it listens to a channel or is named, asks whether the message is meant for it;
 * a help agent's {@code request-judge} asks whether the message asks for help with its topics. Messages that trigger
 * the agent skip the judge.
 *
 * <pre>{@code
 * request-judge:
 *   judge: jev
 *   threshold: 0.5
 * }</pre>
 */
@Getter
@Setter
public class MessageJudgeEntry {
	/**
	 * The question a {@code listen-judge} answers about the last message, unless the file gives its own; {@code {name}}
	 * stands for Yui's name in the server.
	 */
	public static final String LISTEN_QUESTION = "Is the last message meant for {name}, the server's AI girl: addressed to her by "
			+ "name, a reply to her, or someone continuing their conversation with her? Not when people only talk to each other "
			+ "or about her.";

	/**
	 * The question a {@code request-judge} answers about the last message, unless the file gives its own; {@code {topics}}
	 * stands for the agent's topics.
	 */
	public static final String REQUEST_QUESTION = "Does the last message ask for help with {topics}: a real question or request "
			+ "about it? Not when it is chat, thanks, or a remark to someone else.";

	/**
	 * The question a judge of either mode answers about a message that names the agent; {@code {name}} stands for Yui's name in
	 * the server. It is another question than those of the modes: a follow-up without a name is easily meant for her, a
	 * remark with her name as easily about her.
	 */
	public static final String NAMED_QUESTION = "The last message names {name} (Yui, Юи), the server's AI girl. Is it said to her: does "
			+ "its writer greet her, ask her, thank her, tell her something or want her to do something? Not when it tells other "
			+ "people about her, such as what she can do, what happened to her or what someone did with her.";

	/**
	 * The question a judge of either mode answers about a message that is only about the agent; {@code {name}} stands for
	 * Yui's name in the server and {@code {commands}} for its commands, one a line.
	 */
	public static final String COMMANDS_QUESTION = "People talk about {name} (Yui, Юи), a bot with these commands:\n{commands}\nIs the "
			+ "last message, together with what it refers to in the messages before it, about what one of these commands does: does "
			+ "someone need it, ask about it, or say that {name} has or knows something for it? Not when it is about {name} in "
			+ "general, such as how she behaves, runs, is hosted or was made.";

	/**
	 * How likely a message that names the agent must be said to it, or be about one of its commands, for the agent to answer.
	 */
	public static final double NAMED_THRESHOLD = 0.5;

	/**
	 * The judge's name in {@code settings.yml}.
	 */
	private @NotNull String judge = "";

	/**
	 * How likely, from 0 to 1, the judge must hold the answer to be yes for the agent to answer.
	 */
	private double threshold = 0.5;

	/**
	 * How many messages before it the judge reads.
	 */
	private int lines = 8;

	/**
	 * The question the judge answers about the last message; {@code {name}} stands for Yui's name in the server and
	 * {@code {topics}} for the agent's topics. Without it, the question of the agent's mode.
	 */
	private @Nullable String question;

	/**
	 * The question the judge answers for an agent of a mode: the file's, or else {@link #REQUEST_QUESTION} for a help
	 * agent and {@link #LISTEN_QUESTION} for a chat agent.
	 *
	 * @param mode the agent's mode
	 * @return the question, its placeholders not yet filled in
	 */
	public @NotNull String question(@NotNull AgentMode mode) {
		if (question != null) return question;

		return switch (mode) {
			case HELP -> REQUEST_QUESTION;
			case CHAT -> LISTEN_QUESTION;
		};
	}
}
