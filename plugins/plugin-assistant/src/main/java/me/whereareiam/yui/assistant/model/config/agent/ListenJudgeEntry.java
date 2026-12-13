package me.whereareiam.yui.assistant.model.config.agent;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

/**
 * {@code listen-judge} of a chat agent: while it only listens to a channel, a judge of {@code settings.yml} first
 * decides whether a message is meant for it, and only then does it answer. Messages that trigger it skip the judge.
 *
 * <pre>{@code
 * listen-judge:
 *   judge: jev
 *   threshold: 0.5
 * }</pre>
 */
@Getter
@Setter
public class ListenJudgeEntry {
	/**
	 * The question the judge answers about the last message, unless the file gives its own; {@code {name}} stands for
	 * Yui's name in the server.
	 */
	public static final String QUESTION = "Is the last message meant for {name}, the server's AI girl: addressed to her by name, "
			+ "a reply to her, or someone continuing their conversation with her? Not when people only talk to each other or "
			+ "about her.";

	/**
	 * The judge's name in {@code settings.yml}.
	 */
	private @NotNull String judge = "";

	/**
	 * How likely, from 0 to 1, a message must be meant for the agent for it to answer.
	 */
	private double threshold = 0.5;

	/**
	 * How many messages before it the judge reads.
	 */
	private int lines = 8;

	private @NotNull String question = QUESTION;
}
