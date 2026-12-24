package me.whereareiam.yui.api.authority;

import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps channels open to the members their access entries let in, the way Yui keeps the channels of
 * {@code channels/}: each member an entry lets in gets a permission overwrite of their own on the channel, nobody
 * else sees it, and Yui checks again whenever a member's facts or roles change, when they join, and every hour. Nothing
 * shows on members' profiles; no role is made. An entry with no {@code requires:} is for everyone and becomes the
 * channel's {@code @everyone} overwrite instead.
 *
 * <p>A private thread has no overwrites: there each member an entry lets in at a level that writes in threads
 * ({@code write} or {@code moderate}) is added to the thread, and taken out again once they no longer pass. A
 * {@code read} or {@code voice} entry, and an entry for everyone, let nobody into a private thread.</p>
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
	 * longer pass lose their overwrite; a {@link AccessChange#CHECKED} change that takes access from more members at once
	 * than {@code authority.yml} allows waits for an operator's confirmation, a {@link AccessChange#CHOSEN} one never does.
	 *
	 * <pre>{@code
	 * channelAccess.keep(room.getIdLong(), "rooms." + room.getId() + ".access", invitedOnly, AccessChange.CHOSEN);
	 * }</pre>
	 *
	 * @param channel the channel, category or thread, by id
	 * @param path    where the entries come from, for errors and the log, such as {@code rooms.123.access}
	 * @param entries the entries
	 * @param change  why the entries change
	 * @throws me.whereareiam.conditia.exception.ConditionException when an entry names an unknown condition, or one about
	 *                                                              an interaction rather than a member
	 */
	void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries, @NotNull AccessChange change);

	/**
	 * Keeps a channel open to the entries as a {@link AccessChange#CHECKED} change.
	 *
	 * @see #keep(long, String, List, AccessChange)
	 */
	default void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries) {
		keep(channel, path, entries, AccessChange.CHECKED);
	}

	/**
	 * The highest level the entries a channel is kept with give a member, the way a check would let them in. Like every
	 * check of requirements it does not wait on Discord.
	 *
	 * <pre>{@code
	 * channelAccess.level(thread.getIdLong(), member)
	 *         .thenAccept(level -> moderates = level.filter(AccessLevel.MODERATE::equals).isPresent());
	 * }</pre>
	 *
	 * @param channel the channel, category or thread, by id
	 * @param member  the member, by user id
	 * @return the level, empty when no entry with a level lets them in, or the channel is not kept
	 */
	@NotNull CompletableFuture<Optional<AccessLevel>> level(long channel, long member);

	/**
	 * Who sees a channel or category of the server, as entries: those {@code channels/} declares for it, and where its
	 * permissions are left to Discord, one for each overwrite and role that lets members see it or keeps them from it.
	 * They follow the files and Discord, so ask again after {@code /yui reload}.
	 *
	 * <pre>{@code
	 * boolean open = channelAccess.entries(category.getIdLong()).stream().anyMatch(AccessEntry::isForEveryone);
	 * }</pre>
	 *
	 * @param channel the channel or category, by id
	 * @return the entries; none when nobody but Yui sees it, or the server has no such channel
	 */
	@NotNull List<AccessEntry> entries(long channel);

	/**
	 * Stops keeping a channel. Its overwrites stay as they are; a deleted channel is let go by itself.
	 *
	 * @param channel the channel, by id
	 */
	void release(long channel);
}
