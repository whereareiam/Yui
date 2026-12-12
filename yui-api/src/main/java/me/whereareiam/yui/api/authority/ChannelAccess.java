package me.whereareiam.yui.api.authority;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Keeps channels open to the members their access entries let in, the way Yui keeps the channels of
 * {@code channels.yml}: each member an entry lets in gets a permission overwrite of their own on the channel, nobody
 * else sees it, and Yui checks again whenever a member's facts or roles change, when they join, and every hour. Nothing
 * shows on members' profiles; no role is made.
 *
 * <p>A plugin keeps the channels it makes, such as a room or a ticket. Its paths are named with its id, and the channels
 * it keeps are let go when it stops: their overwrites stay as they are until it keeps them again.</p>
 *
 * <pre>{@code
 * channelAccess.keep(room.getIdLong(), "rooms." + room.getId() + ".access", List.of(
 *         new AccessEntry(AccessLevel.VOICE, requires, null, null)
 * ));
 * }</pre>
 */
public interface ChannelAccess {
	/**
	 * Keeps a channel open to the entries, in place of what it was kept with before. Members already let in by Yui who no
	 * longer pass lose their overwrite; when that is more members at once than {@code channels.yml} allows, the change
	 * waits for an operator's confirmation.
	 *
	 * @param channel the channel, category or thread, by id
	 * @param path    where the entries come from, for errors and the log, such as {@code rooms.123.access}
	 * @param entries the entries
	 * @throws me.whereareiam.conditia.exception.ConditionException when an entry names an unknown condition, or one about
	 *                                                              an interaction rather than a member
	 */
	void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries);

	/**
	 * Stops keeping a channel. Its overwrites stay as they are; a deleted channel is let go by itself.
	 *
	 * @param channel the channel, by id
	 */
	void release(long channel);
}
