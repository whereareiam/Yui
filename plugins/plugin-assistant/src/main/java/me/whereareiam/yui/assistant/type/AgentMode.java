package me.whereareiam.yui.assistant.type;

/**
 * When an agent speaks in its channels.
 */
public enum AgentMode {
	/**
	 * It answers when its triggers hold, and every other message in its channels and their threads that asks for help
	 * with its topics.
	 */
	HELP,
	/**
	 * It answers when its triggers hold, and keeps listening for a while after, answering what is meant for it.
	 */
	CHAT
}
