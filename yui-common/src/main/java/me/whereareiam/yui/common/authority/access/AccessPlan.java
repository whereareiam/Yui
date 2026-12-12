package me.whereareiam.yui.common.authority.access;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * What one check of a channel changes: the members whose overwrite Yui writes, the members whose overwrite it takes,
 * and the takes that wait for confirmation because too many members would lose access at once.
 *
 * <p>Yui writes an overwrite for each member who passes and has none, or one it wrote that differs. A member with an
 * overwrite Yui did not write keeps it as it is, whether they pass or not. Yui takes only overwrites it wrote, from
 * members who no longer pass.</p>
 */
@Value
class AccessPlan {
	/**
	 * The overwrites to write, by member.
	 */
	@NotNull Map<Long, Overwrite> writes;

	/**
	 * The members whose overwrite to take.
	 */
	@NotNull Set<Long> takes;

	/**
	 * The members whose overwrite would be taken, waiting for confirmation.
	 */
	@NotNull Set<Long> held;

	/**
	 * @param passing   the overwrite each member who passes should have
	 * @param existing  the member overwrites the channel has now, by member
	 * @param written   the members whose overwrite Yui wrote
	 * @param massTake  how many members may lose access in one check before the takes wait
	 * @param confirmed members whose take an operator confirmed, which never wait
	 * @return the plan
	 */
	static @NotNull AccessPlan of(@NotNull Map<Long, Overwrite> passing, @NotNull Map<Long, Overwrite> existing,
								  @NotNull Set<Long> written, int massTake, @NotNull Set<Long> confirmed) {
		Map<Long, Overwrite> writes = new HashMap<>();
		passing.forEach((member, wanted) -> {
			Overwrite now = existing.get(member);
			if (now != null && !written.contains(member)) return;
			if (!wanted.equals(now)) writes.put(member, wanted);
		});

		Set<Long> takes = new HashSet<>();
		Set<Long> counted = new HashSet<>();
		for (long member : written) {
			if (passing.containsKey(member)) continue;

			takes.add(member);
			if (!confirmed.contains(member)) counted.add(member);
		}
		if (counted.size() <= massTake) return new AccessPlan(writes, takes, Set.of());

		takes.removeAll(counted);

		return new AccessPlan(writes, takes, counted);
	}

	/**
	 * @return whether the plan changes nothing
	 */
	boolean isEmpty() {
		return writes.isEmpty() && takes.isEmpty();
	}
}
