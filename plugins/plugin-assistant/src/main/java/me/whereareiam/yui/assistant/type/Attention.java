package me.whereareiam.yui.assistant.type;

/**
 * How a message concerns the agent that hears it, which decides whether the agent has to answer.
 */
public enum Attention {
	/**
	 * It is meant for the agent: it triggered the agent, or named it and was judged said to it. It is always answered.
	 */
	ADDRESSED,
	/**
	 * It holds what the agent {@code considers}, such as its name, and may be said to the agent or only be about it; no
	 * judge told which. The agent tells that itself.
	 */
	NAMED,
	/**
	 * It names the agent and was judged to be about it, not said to it, and about one of its commands. The agent joins in with
	 * what that command does.
	 */
	DISCUSSED,
	/**
	 * It neither triggered nor named the agent, which only listens to its channel. The agent may stay silent.
	 */
	OVERHEARD
}
