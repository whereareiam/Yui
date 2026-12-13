package me.whereareiam.yui.common.authority.access.plan;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * What one check of a channel changes: the overwrites Yui writes and takes, of members and of roles, and the takes
 * that wait for confirmation because too many members would lose access at once.
 *
 * <p>Yui writes an overwrite for each role the entries are written by, whether the role had one or not, and from
 * then on the role's overwrite is its own. It writes an overwrite for each member who passes, is not covered by
 * those roles, and has none, or one it wrote that differs. A member with an overwrite Yui did not write keeps it as it
 * is, whether they pass or not. Yui takes only overwrites it wrote: a member's from a member who no longer passes or
 * whom roles now cover, and, in a check of the whole channel, a role's that the entries no longer ask for. A member
 * whom roles cover keeps access when their own overwrite goes, so only the others count as losing it.</p>
 */
@Value
public class AccessPlan {
	/**
	 * The most overwrites Discord lets a channel have.
	 */
	public static final int LIMIT = 100;

	/**
	 * The members' overwrites to write and take.
	 */
	@NotNull Changes members;

	/**
	 * The roles' overwrites to write and take.
	 */
	@NotNull Changes roles;

	/**
	 * The members who would lose access, waiting for confirmation.
	 */
	@NotNull Set<Long> held;

	/**
	 * The roles whose overwrite would be taken, waiting with the members who would lose access by it.
	 */
	@NotNull Set<Long> heldRoles;

	/**
	 * How many overwrites the channel has more after the plan, fewer when negative.
	 */
	int growth;

	/**
	 * @param wanted    what the channel's entries ask for
	 * @param present   what the channel has
	 * @param massTake  how many members may lose access in one check before the takes wait
	 * @param confirmed members whose loss of access an operator confirmed, which never waits
	 * @return the plan
	 */
	public static @NotNull AccessPlan of(@NotNull Wanted wanted, @NotNull Present present, int massTake, @NotNull Set<Long> confirmed) {
		Map<Long, Overwrite> roleWrites = new HashMap<>();
		wanted.getEntries().getOverwrites().forEach((role, overwrite) -> {
			boolean ours = present.getWrittenRoles().contains(role);
			if (!ours || !overwrite.equals(present.getRoles().get(role))) roleWrites.put(role, overwrite);
		});
		Set<Long> roleTakes = new HashSet<>();
		if (wanted.isWhole()) present.getWrittenRoles().stream()
				.filter(role -> !wanted.getEntries().getOverwrites().containsKey(role))
				.forEach(roleTakes::add);

		Set<Long> takes = new HashSet<>();
		Set<Long> losing = new HashSet<>();
		for (long member : present.getWrittenMembers()) {
			if (wanted.getMembers().containsKey(member)) continue;

			takes.add(member);
			if (!confirmed.contains(member) && !wanted.getCovered().contains(member)) losing.add(member);
		}
		Set<Long> losingByRoles = losingByRoles(wanted, present, roleTakes, confirmed);

		Set<Long> held = new HashSet<>(losing);
		held.addAll(losingByRoles);
		Set<Long> heldRoles = new HashSet<>();
		if (held.size() <= massTake) held.clear();
		else {
			takes.removeAll(losing);
			roleTakes.stream()
					.filter(role -> present.getHolders().getOrDefault(role, Set.of()).stream().anyMatch(losingByRoles::contains))
					.forEach(heldRoles::add);
			roleTakes.removeAll(heldRoles);
		}

		Changes members = new Changes(memberWrites(wanted, present), takes);
		Changes roles = new Changes(roleWrites, roleTakes);
		int growth = members.growth(present.getMembers().keySet()) + roles.growth(present.getRoles().keySet());

		return new AccessPlan(members, roles, held, heldRoles, growth);
	}

	/**
	 * @return whether the plan changes nothing
	 */
	public boolean isEmpty() {
		return members.isEmpty() && roles.isEmpty();
	}

	/**
	 * @param before how many overwrites the channel has before the plan, with those of {@code @everyone} and Yui
	 * @return whether the channel stays within Discord's {@link #LIMIT} after the plan
	 */
	public boolean fits(int before) {
		return before + growth <= LIMIT;
	}

	private static Map<Long, Overwrite> memberWrites(Wanted wanted, Present present) {
		Map<Long, Overwrite> writes = new HashMap<>();
		wanted.getMembers().forEach((member, overwrite) -> {
			Overwrite now = present.getMembers().get(member);
			if (now != null && !present.getWrittenMembers().contains(member)) return;
			if (!overwrite.equals(now)) writes.put(member, overwrite);
		});

		return writes;
	}

	// The holders of the roles taken who keep no access: neither passing, nor holding a role the entries still ask for.
	private static Set<Long> losingByRoles(Wanted wanted, Present present, Set<Long> roleTakes, Set<Long> confirmed) {
		Set<Long> keeping = new HashSet<>(wanted.getMembers().keySet());
		keeping.addAll(wanted.getCovered());
		keeping.addAll(confirmed);
		wanted.getEntries().getOverwrites().keySet().forEach(role -> keeping.addAll(present.getHolders().getOrDefault(role, Set.of())));

		Set<Long> losing = new HashSet<>();
		roleTakes.forEach(role -> present.getHolders().getOrDefault(role, Set.of()).stream()
				.filter(member -> !keeping.contains(member))
				.forEach(losing::add));

		return losing;
	}
}
