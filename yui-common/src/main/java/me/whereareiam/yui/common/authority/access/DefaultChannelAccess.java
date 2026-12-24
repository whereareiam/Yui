package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps channels open to the members their entries let in, for {@code channels/} and for plugins: an entry roles stand
 * for gets an overwrite of each role, each other member who passes gets an overwrite of their own, and
 * {@code @everyone} gets the entries for everyone or cannot see the channel.
 * A check of a whole channel changes all its overwrites in one request; takes that would leave more members without
 * access at once than the file allows wait for confirmation, unless a member chose the change.
 */
@Component
@RequiredArgsConstructor
public class DefaultChannelAccess implements ChannelAccess {
	/**
	 * What Yui keeps for itself on every channel it keeps, so it can go on managing it; a channel Yui makes for Authority
	 * to keep starts with it. Managing the channel's permissions is not in it: Discord lets only an administrator write
	 * that into an overwrite, and Yui has it from its role.
	 */
	public static final @NotNull Set<Permission> SELF = Collections.unmodifiableSet(EnumSet.of(
			Permission.VIEW_CHANNEL, Permission.MANAGE_CHANNEL,
			Permission.MESSAGE_SEND, Permission.MESSAGE_EMBED_LINKS, Permission.MESSAGE_HISTORY
	));

	private final @NotNull KeptChannels kept;
	private final @NotNull ChannelEntries entries;
	private final @NotNull AccessChecks checks;
	private final @NotNull AccessWriter writer;
	private final @NotNull AuthorityWorker worker;

	@Override
	public void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries, @NotNull AccessChange change) {
		kept.keep(channel, path, entries);
		if (change == AccessChange.CHOSEN) checks.chosen(channel);
		else checks.channel(channel);
	}

	@Override
	public @NotNull CompletableFuture<Optional<AccessLevel>> level(long channel, long member) {
		return checks.level(channel, member);
	}

	@Override
	public @NotNull List<AccessEntry> entries(long channel) {
		return entries.of(channel);
	}

	@Override
	public void release(long channel) {
		kept.release(channel);
	}

	/**
	 * Stops keeping every channel of an owner, as when a plugin stops.
	 *
	 * @param owner a plugin's id, or {@code null} for the channels of {@code channels/}
	 */
	public void releaseAll(@Nullable String owner) {
		kept.of(owner).forEach(kept::release);
	}

	/**
	 * @return the channels kept for {@code channels/}
	 */
	public @NotNull Set<Long> declared() {
		return kept.of(null);
	}

	/**
	 * @return whether the channel is kept
	 */
	public boolean keeps(long channel) {
		return kept.get(channel).isPresent();
	}

	/**
	 * Checks one member on every kept channel, after their facts or roles changed or they joined.
	 */
	public void checkMember(long member) {
		checks.member(member);
	}

	/**
	 * Checks every member on one kept channel, as when its overwrites changed.
	 */
	public void checkChannel(long channel) {
		if (keeps(channel)) checks.channel(channel);
	}

	/**
	 * Checks every member on every kept channel.
	 */
	public void checkAll() {
		checks.all();
	}

	/**
	 * Takes the access an operator confirmed taking.
	 */
	public void confirmTake(long channel, @NotNull Set<Long> members) {
		checks.confirmed(channel, members);
	}

	/**
	 * Leaves the overwrites an operator declined taking as they are, of members and of roles, and stops keeping them.
	 */
	public void declineTake(long channel, @NotNull Set<Long> members, @NotNull Set<Long> roles) {
		worker.run("let go of overwrites on " + channel, () -> writer.letGo(channel, members, roles));
	}

	/**
	 * Lets go of a channel that is gone or no longer Yui's, with the overwrites it wrote there.
	 */
	public void forget(long channel) {
		kept.release(channel);
		worker.run("forget channel " + channel, () -> writer.forgetChannel(channel));
	}

	/**
	 * Forgets the overwrites Yui wrote for a member who left.
	 */
	public void forgetMember(long member) {
		worker.run("forget the overwrites of " + member, () -> writer.forgetMember(member));
	}
}
