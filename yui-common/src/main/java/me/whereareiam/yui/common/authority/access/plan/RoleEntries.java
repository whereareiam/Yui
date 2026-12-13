package me.whereareiam.yui.common.authority.access.plan;

import lombok.Value;
import me.whereareiam.yui.api.authority.AccessEntry;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Which entries of a channel roles let members in by, and the overwrite each of those roles gets; the other entries
 * are written per member. Discord lets a member in by any role they hold, so an entry roles stand for becomes an
 * overwrite of each of its roles, carrying every entry the role stands for. Across roles Discord lets what one role
 * allows win over what another denies, so an entry whose deny another such entry allows is written per member, where
 * a deny wins.
 */
@Value
public class RoleEntries {
	/**
	 * By entry, the ids of the roles it is written by; empty for an entry written per member or for everyone.
	 */
	@NotNull List<Set<Long>> roles;

	/**
	 * The overwrite of each role, by its id.
	 */
	@NotNull Map<Long, Overwrite> overwrites;

	/**
	 * The entries written per member, by their place in the channel's entries.
	 */
	@NotNull List<Integer> perMember;

	/**
	 * @param entries  the channel's entries
	 * @param standing by entry, the ids of the roles that stand for its {@code requires:}, empty when none do
	 * @return which entries roles let members in by
	 */
	public static @NotNull RoleEntries of(@NotNull List<AccessEntry> entries, @NotNull List<Optional<Set<Long>>> standing) {
		List<Integer> backed = IntStream.range(0, entries.size())
				.filter(index -> !entries.get(index).isForEveryone() && standing.get(index).filter(ids -> !ids.isEmpty()).isPresent())
				.boxed()
				.toList();
		List<Integer> byRoles = backed.stream().filter(index -> !deniesWhatOthersAllow(entries, backed, index)).toList();

		List<Set<Long>> roles = new ArrayList<>(Collections.nCopies(entries.size(), Set.of()));
		Map<Long, List<AccessEntry>> carried = new HashMap<>();
		for (int index : byRoles) {
			roles.set(index, standing.get(index).orElseThrow());
			roles.get(index).forEach(role -> carried.computeIfAbsent(role, ignored -> new ArrayList<>()).add(entries.get(index)));
		}

		Map<Long, Overwrite> overwrites = new HashMap<>();
		carried.forEach((role, carriedEntries) -> overwrites.put(role, Overwrite.of(carriedEntries).orElseThrow()));
		List<Integer> perMember = IntStream.range(0, entries.size())
				.filter(index -> !entries.get(index).isForEveryone() && !byRoles.contains(index))
				.boxed()
				.toList();

		return new RoleEntries(List.copyOf(roles), Map.copyOf(overwrites), perMember);
	}

	/**
	 * @param size how many entries the channel has
	 * @return every entry written per member, as in a private thread, which has no overwrites
	 */
	public static @NotNull RoleEntries none(int size) {
		return new RoleEntries(Collections.nCopies(size, Set.of()), Map.of(), IntStream.range(0, size).boxed().toList());
	}

	/**
	 * Whether a member's roles let them in as far as the entries they pass do, so they need no overwrite of their own:
	 * every entry is written by roles, and they hold one of each entry's roles.
	 *
	 * @param matched the entries the member passes, by their place, none for everyone
	 * @param held    the ids of the roles the member holds
	 * @return whether the roles cover them; never when they pass no entry
	 */
	public boolean covers(@NotNull List<Integer> matched, @NotNull Set<Long> held) {
		return !matched.isEmpty() && matched.stream().allMatch(index -> roles.get(index).stream().anyMatch(held::contains));
	}

	// Whether the entry denies a permission another entry written by roles allows.
	private static boolean deniesWhatOthersAllow(List<AccessEntry> entries, List<Integer> backed, int index) {
		Set<Permission> denied = entries.get(index).getDeny();
		if (denied.isEmpty()) return false;

		EnumSet<Permission> allowed = EnumSet.noneOf(Permission.class);
		backed.stream().filter(other -> other != index).forEach(other -> allowed.addAll(entries.get(other).allowed()));

		return denied.stream().anyMatch(allowed::contains);
	}
}
