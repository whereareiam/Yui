package me.whereareiam.yui.assistant.chat;

import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Picks the member an agent calls for help: one of the members of the roles who is online, the next after the one it
 * called last, so it is not always the same person; never the member it needs help with, and never a bot. Who it called
 * last is kept while Yui runs.
 */
@Component
public class StaffPick {
	// The member each agent called last, by the agent's name.
	private final Map<String, Long> last = new ConcurrentHashMap<>();

	/**
	 * @param agent   the agent's name
	 * @param guild   the server
	 * @param roles   the roles' ids
	 * @param exclude the member it needs help with
	 * @return the member to call, or empty when no member of the roles is online
	 */
	public @NotNull Optional<Member> pick(@NotNull String agent, @NotNull Guild guild, @NotNull Collection<Long> roles, long exclude) {
		List<Member> online = roles.stream()
				.map(guild::getRoleById)
				.filter(Objects::nonNull)
				.flatMap((Role role) -> guild.getMembersWithRoles(role).stream())
				.filter(member -> !member.getUser().isBot() && member.getIdLong() != exclude)
				.filter(member -> member.getOnlineStatus() == OnlineStatus.ONLINE)
				.distinct()
				.sorted(Comparator.comparingLong(Member::getIdLong))
				.toList();
		if (online.isEmpty()) return Optional.empty();

		long previous = last.getOrDefault(agent, Long.MIN_VALUE);
		Member next = online.stream().filter(member -> member.getIdLong() > previous).findFirst().orElse(online.getFirst());
		last.put(agent, next.getIdLong());

		return Optional.of(next);
	}
}
