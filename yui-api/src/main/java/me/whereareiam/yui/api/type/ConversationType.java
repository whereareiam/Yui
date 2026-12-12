package me.whereareiam.yui.api.type;

/**
 * Where a conversation happens. {@code conversations.yml} says which of them this server allows and in which order
 * they are tried; a conversation with more than one member is never direct, and only a call that names
 * {@link #VOICE} gets a voice channel.
 */
public enum ConversationType {
	/**
	 * A direct message. Fails when the member does not accept direct messages from Yui.
	 */
	DIRECT,

	/**
	 * A private thread under a channel. Discord archives it when it goes quiet and keeps it readable; staff see it
	 * through Manage Threads on that channel, or because Yui adds them.
	 */
	THREAD,

	/**
	 * A temporary text channel in one of the configured categories, with permissions of its own; Yui deletes it when
	 * the conversation closes.
	 */
	CHANNEL,

	/**
	 * A temporary voice channel in the category the call names or one of the configured ones, with permissions of its
	 * own and its own text chat; it closes once it stood empty for a while, and Yui deletes it.
	 */
	VOICE
}
