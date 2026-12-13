package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.common.authority.access.plan.AccessPlan;
import me.whereareiam.yui.common.authority.access.plan.Changes;
import me.whereareiam.yui.common.authority.access.plan.Overwrite;
import me.whereareiam.yui.common.authority.access.plan.Wanted;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.managers.channel.attribute.IPermissionContainerManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Writes a channel's plan in one request, with {@code @everyone} kept out, or given the entries for everyone, and Yui
 * itself kept in so it can go on managing the channel, and remembers which members' and roles' overwrites Yui wrote. A
 * plan that would leave the channel more overwrites than Discord allows is not sent: the channel stays as it is, and a
 * warning names it and its entries written per member. A private thread has no overwrites: its plan adds members to it
 * and takes them out, and Yui remembers whom it added. Takes that wait are handed to the queue.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class AccessWriter {
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull PendingQueue pending;

	/**
	 * @return the members whose overwrite on the channel Yui wrote
	 */
	@NotNull Set<Long> written(long channel) {
		return persistence.overwrites(channel);
	}

	/**
	 * @return the roles whose overwrite on the channel Yui wrote
	 */
	@NotNull Set<Long> writtenRoles(long channel) {
		return persistence.roleOverwrites(channel);
	}

	/**
	 * Writes the plan.
	 *
	 * @param kept   the channel as it is kept: its path is Discord's reason for the change
	 * @param wanted what the plan was made for: whether it covers every member, so nothing waits for the channel unless
	 *               it says so, and which entries are written per member
	 */
	void apply(@NotNull Guild guild, @NotNull GuildChannel target, @NotNull KeptChannels.Kept kept, @NotNull Wanted wanted,
			   @NotNull AccessPlan plan) {
		if (target instanceof ThreadChannel thread) {
			admit(thread, plan.getMembers());
			hold(thread, plan, wanted.isWhole());
			return;
		}

		if (!(target instanceof IPermissionContainer container)) return;

		int before = container.getPermissionOverrides().size()
				+ (container.getPermissionOverride(guild.getPublicRole()) == null ? 1 : 0)
				+ (container.getPermissionOverride(guild.getSelfMember()) == null ? 1 : 0);
		if (plan.fits(before)) write(guild, container, kept, plan, wanted.isWhole());
		else refuse(container, kept, wanted, before + plan.getGrowth());
	}

	private void write(Guild guild, IPermissionContainer container, KeptChannels.Kept kept, AccessPlan plan, boolean whole) {
		long channel = container.getIdLong();
		IPermissionContainerManager<?, ?> manager = container.getManager();
		boolean changed = everyone(manager, container, guild.getPublicRole(), kept.everyone().orElse(null))
				| keepSelf(manager, container, guild.getSelfMember());

		Changes members = plan.getMembers();
		Changes roles = plan.getRoles();
		roles.getWrites().forEach((role, overwrite) -> manager.putRolePermissionOverride(role, overwrite.getAllow(), overwrite.getDeny()));
		members.getWrites().forEach((member, overwrite) ->
				manager.putMemberPermissionOverride(member, overwrite.getAllow(), overwrite.getDeny()));

		Set<Long> present = new HashSet<>();
		container.getPermissionOverrides().forEach(override -> present.add(override.getIdLong()));
		members.getTakes().stream().filter(present::contains).forEach(manager::removePermissionOverride);
		roles.getTakes().stream().filter(present::contains).forEach(manager::removePermissionOverride);

		if (changed || !plan.isEmpty()) manager.reason(kept.getPath()).complete();
		if (!members.getWrites().isEmpty()) persistence.wroteOverwrites(channel, members.getWrites().keySet());
		if (!members.getTakes().isEmpty()) persistence.forgetOverwrites(channel, members.getTakes());
		if (!roles.getWrites().isEmpty()) persistence.wroteRoleOverwrites(channel, roles.getWrites().keySet());
		if (!roles.getTakes().isEmpty()) persistence.forgetRoleOverwrites(channel, roles.getTakes());
		if (!plan.isEmpty()) log.info("[Authority] {}: let {} in, took {} out; wrote {} roles, took {}", container.getName(),
				members.getWrites().size(), members.getTakes().size(), roles.getWrites().size(), roles.getTakes().size());

		hold(container, plan, whole);
	}

	// Discord refuses a channel more overwrites than its limit, so nothing is sent and the channel keeps what it has. The
	// check of the whole channel warns; a member's check, which follows every change of a member, says so in debug only.
	private static void refuse(IPermissionContainer container, KeptChannels.Kept kept, Wanted wanted, int after) {
		if (!wanted.isWhole()) {
			log.debug("[Authority] {}: a member's change would pass Discord's {} overwrites, so it is not made", container.getName(),
					AccessPlan.LIMIT);
			return;
		}

		String perMember = wanted.getEntries().getPerMember().stream()
				.map(index -> kept.getPlaces().get(index).path())
				.collect(Collectors.joining(", "));

		log.warn("[Authority] {} ({}): its access needs {} overwrites, more than Discord's {}, so it stays as it is. {} members "
						+ "need an overwrite of their own, by the entries roles cannot stand for: {}", container.getName(), kept.getPath(),
				after, AccessPlan.LIMIT, wanted.getMembers().size(), perMember.isEmpty() ? "none" : perMember);
	}

	/**
	 * Leaves the overwrites an operator declined taking as they are, of members and of roles, and stops keeping them.
	 */
	void letGo(long channel, @NotNull Set<Long> members, @NotNull Set<Long> roles) {
		persistence.forgetOverwrites(channel, members);
		persistence.forgetRoleOverwrites(channel, roles);
		pending.take(channel, null);
	}

	/**
	 * Forgets the overwrites Yui wrote on a channel that is gone or let go, of members and of roles.
	 */
	void forgetChannel(long channel) {
		persistence.forgetChannelOverwrites(channel);
		pending.forget(channel);
	}

	/**
	 * Forgets the overwrites Yui wrote for a member who left.
	 */
	void forgetMember(long member) {
		persistence.forgetMember(member);
	}

	// A private thread: the members who pass are added to it, those Yui added who no longer pass are taken out.
	private void admit(ThreadChannel thread, Changes members) {
		long channel = thread.getIdLong();
		members.getWrites().keySet().forEach(member -> thread.addThreadMemberById(member).complete());
		members.getTakes().forEach(member -> thread.removeThreadMemberById(member).complete());

		if (!members.getWrites().isEmpty()) persistence.wroteOverwrites(channel, members.getWrites().keySet());
		if (!members.getTakes().isEmpty()) persistence.forgetOverwrites(channel, members.getTakes());
		if (!members.isEmpty())
			log.info("[Authority] {}: added {}, took {} out", thread.getName(), members.getWrites().size(), members.getTakes().size());
	}

	private void hold(GuildChannel container, AccessPlan plan, boolean whole) {
		long channel = container.getIdLong();
		if (plan.getHeld().isEmpty()) {
			if (whole) pending.take(channel, null);
			return;
		}

		log.warn("[Authority] {}: {} members would lose access at once; that waits for confirmation",
				container.getName(), plan.getHeld().size());
		pending.take(channel, new Pending.Take(channel, container.getName(), Set.copyOf(plan.getHeld()), Set.copyOf(plan.getHeldRoles())));
	}

	// The entries for everyone are @everyone's overwrite; without them @everyone cannot see the channel.
	private static boolean everyone(IPermissionContainerManager<?, ?> manager, IPermissionContainer container, Role everyone,
									@Nullable Overwrite wanted) {
		if (wanted == null) return keepOut(manager, container, everyone);

		PermissionOverride now = container.getPermissionOverride(everyone);
		if (now != null && now.getAllowed().equals(wanted.getAllow()) && now.getDenied().equals(wanted.getDeny())) return false;

		manager.putRolePermissionOverride(everyone.getIdLong(), wanted.getAllow(), wanted.getDeny());

		return true;
	}

	private static boolean keepOut(IPermissionContainerManager<?, ?> manager, IPermissionContainer container, Role everyone) {
		PermissionOverride now = container.getPermissionOverride(everyone);
		if (now != null && now.getDenied().contains(Permission.VIEW_CHANNEL)) return false;

		EnumSet<Permission> allow = now == null ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(now.getAllowed());
		EnumSet<Permission> deny = now == null ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(now.getDenied());
		allow.remove(Permission.VIEW_CHANNEL);
		deny.add(Permission.VIEW_CHANNEL);
		manager.putRolePermissionOverride(everyone.getIdLong(), allow, deny);

		return true;
	}

	private static boolean keepSelf(IPermissionContainerManager<?, ?> manager, IPermissionContainer container, Member self) {
		PermissionOverride now = container.getPermissionOverride(self);
		if (now != null && now.getAllowed().containsAll(DefaultChannelAccess.SELF)) return false;

		EnumSet<Permission> allow = EnumSet.copyOf(DefaultChannelAccess.SELF);
		if (now != null) allow.addAll(now.getAllowed());
		manager.putMemberPermissionOverride(self.getIdLong(), allow, EnumSet.noneOf(Permission.class));

		return true;
	}
}
