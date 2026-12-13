package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.common.authority.access.plan.Overwrite;
import me.whereareiam.yui.common.authority.access.plan.Present;
import me.whereareiam.yui.common.authority.access.plan.RoleEntries;
import me.whereareiam.yui.common.authority.access.plan.Wanted;
import me.whereareiam.yui.common.permission.RequirementRoles;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.ThreadMember;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Reads a kept channel for a check: which of its entries roles stand for, alone or laid over one another, by roles of
 * the guild other than {@code @everyone}, and what overwrites it has now and which of them Yui wrote.
 */
@Component
@RequiredArgsConstructor
class ChannelState {
	private final @NotNull RequirementRoles roles;
	private final @NotNull AccessWriter writer;

	/**
	 * @return which entries of the channel roles stand for; none in a private thread, which has no overwrites
	 */
	@NotNull RoleEntries byRoles(@NotNull Guild guild, @NotNull KeptChannels.Kept kept, @NotNull GuildChannel target) {
		List<AccessEntry> entries = kept.getEntries();
		if (target instanceof ThreadChannel) return RoleEntries.none(entries.size());

		long everyone = guild.getPublicRole().getIdLong();
		List<Optional<List<Set<Long>>>> conditions = entries.stream()
				.map(entry -> roles.each(entry.getRequires()).filter(each -> each.stream().allMatch(ids -> existing(guild, everyone, ids))))
				.toList();

		return RoleEntries.of(entries, conditions);
	}

	// Whether every role exists in the guild and is not @everyone, so its overwrite says what it should.
	private static boolean existing(Guild guild, long everyone, Set<Long> ids) {
		return ids.stream().allMatch(id -> id != everyone && guild.getRoleById(id) != null);
	}

	/**
	 * @param wanted    what the check asks for
	 * @param concerned the members the check is about
	 * @return what the channel has of those members and of every role, with the holders of the roles that matter
	 */
	@NotNull Present present(@NotNull Guild guild, @NotNull GuildChannel target, @NotNull Wanted wanted,
							 @NotNull Predicate<Long> concerned) {
		Map<Long, Overwrite> members = new HashMap<>();
		members(target, wanted.getMembers()).forEach((member, overwrite) -> {
			if (concerned.test(member)) members.put(member, overwrite);
		});
		Set<Long> written = writer.written(target.getIdLong()).stream().filter(concerned).collect(Collectors.toSet());
		Set<Long> writtenRoles = writer.writtenRoles(target.getIdLong());

		Set<Long> relevant = new HashSet<>(writtenRoles);
		relevant.addAll(wanted.getEntries().getOverwrites().keySet());
		Map<Long, Set<Long>> holders = new HashMap<>();
		relevant.forEach(role -> holders.put(role, holders(guild, role)));

		return new Present(members, written, roles(target), writtenRoles, holders);
	}

	// What each member has on the channel now: their overwrite, or in a private thread being in it, which counts as
	// having what they should have.
	private static Map<Long, Overwrite> members(GuildChannel target, Map<Long, Overwrite> passing) {
		Map<Long, Overwrite> existing = new HashMap<>();
		if (target instanceof ThreadChannel thread) {
			for (ThreadMember member : thread.retrieveThreadMembers().complete())
				existing.put(member.getIdLong(), passing.getOrDefault(member.getIdLong(), Overwrite.NONE));

			return existing;
		}

		if (target instanceof IPermissionContainer container)
			for (PermissionOverride override : container.getMemberPermissionOverrides())
				existing.put(override.getIdLong(), new Overwrite(override.getAllowed(), override.getDenied()));

		return existing;
	}

	// The roles' overwrites on the channel, @everyone's aside.
	private static Map<Long, Overwrite> roles(GuildChannel target) {
		Map<Long, Overwrite> existing = new HashMap<>();
		if (target instanceof IPermissionContainer container)
			for (PermissionOverride override : container.getRolePermissionOverrides()) {
				Role role = override.getRole();
				if (role == null || role.isPublicRole()) continue;

				existing.put(override.getIdLong(), new Overwrite(override.getAllowed(), override.getDenied()));
			}

		return existing;
	}

	private static Set<Long> holders(Guild guild, long id) {
		Role role = guild.getRoleById(id);
		if (role == null) return Set.of();

		return guild.getMembersWithRoles(role).stream().map(Member::getIdLong).collect(Collectors.toSet());
	}
}
