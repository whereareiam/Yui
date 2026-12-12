package me.whereareiam.yui.assistant.type;

/**
 * When an agent speaks in its channels.
 */
public enum AgentMode {
	/**
	 * It answers every new post or question in its channels, and the follow-ups of whoever asked.
	 */
	HELP,
	/**
	 * It answers when mentioned, replied to or named by a trigger word, and keeps listening for a while after.
	 */
	CHAT
}
