package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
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

/**
 * Writes a channel's plan in one request, with {@code @everyone} kept out, or given the entries for everyone, and Yui
 * itself kept in so it can go on managing the channel, and remembers which members' overwrites Yui wrote. A private
 * thread has no overwrites: its plan adds members to it and takes them out, and Yui remembers whom it added. Takes that
 * wait are handed to the queue.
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
	 * Writes the plan.
	 *
	 * @param kept  the channel as it is kept: its path is Discord's reason for the change
	 * @param whole whether the plan covers every member, so nothing waits for the channel unless it says so
	 */
	void apply(@NotNull Guild guild, @NotNull GuildChannel target, @NotNull KeptChannels.Kept kept,
			   @NotNull AccessPlan plan, boolean whole) {
		if (target instanceof ThreadChannel thread) {
			admit(thread, plan);
			hold(thread, plan, whole);
			return;
		}

		if (target instanceof IPermissionContainer container) write(guild, container, kept, plan, whole);
	}

	private void write(Guild guild, IPermissionContainer container, KeptChannels.Kept kept, AccessPlan plan, boolean whole) {
		long channel = container.getIdLong();
		IPermissionContainerManager<?, ?> manager = container.getManager();
		boolean changed = everyone(manager, container, guild.getPublicRole(), kept.everyone().orElse(null))
				| keepSelf(manager, container, guild.getSelfMember());

		plan.getWrites().forEach((member, overwrite) ->
				manager.putMemberPermissionOverride(member, overwrite.getAllow(), overwrite.getDeny()));
		Set<Long> present = new HashSet<>();
		container.getMemberPermissionOverrides().forEach(override -> present.add(override.getIdLong()));
		plan.getTakes().stream().filter(present::contains).forEach(manager::removePermissionOverride);

		if (changed || !plan.isEmpty()) manager.reason(kept.getPath()).complete();
		if (!plan.getWrites().isEmpty()) persistence.wroteOverwrites(channel, plan.getWrites().keySet());
		if (!plan.getTakes().isEmpty()) persistence.forgetOverwrites(channel, plan.getTakes());
		if (!plan.isEmpty())
			log.info("[Authority] {}: let {} in, took {} out", container.getName(), plan.getWrites().size(), plan.getTakes().size());

		hold(container, plan, whole);
	}

	/**
	 * Leaves overwrites an operator declined taking as they are, and stops keeping them.
	 */
	void letGo(long channel, @NotNull Set<Long> members) {
		persistence.forgetOverwrites(channel, members);
		pending.take(channel, null);
	}

	/**
	 * Forgets the overwrites Yui wrote on a channel that is gone or let go.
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
	private void admit(ThreadChannel thread, AccessPlan plan) {
		long channel = thread.getIdLong();
		plan.getWrites().keySet().forEach(member -> thread.addThreadMemberById(member).complete());
		plan.getTakes().forEach(member -> thread.removeThreadMemberById(member).complete());

		if (!plan.getWrites().isEmpty()) persistence.wroteOverwrites(channel, plan.getWrites().keySet());
		if (!plan.getTakes().isEmpty()) persistence.forgetOverwrites(channel, plan.getTakes());
		if (!plan.isEmpty())
			log.info("[Authority] {}: added {}, took {} out", thread.getName(), plan.getWrites().size(), plan.getTakes().size());
	}

	private void hold(GuildChannel container, AccessPlan plan, boolean whole) {
		long channel = container.getIdLong();
		if (plan.getHeld().isEmpty()) {
			if (whole) pending.take(channel, null);
			return;
		}

		log.warn("[Authority] {}: {} members would lose access at once; that waits for confirmation",
				container.getName(), plan.getHeld().size());
		pending.take(channel, new Pending.Take(channel, container.getName(), Set.copyOf(plan.getHeld())));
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
