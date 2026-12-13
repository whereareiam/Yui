package me.whereareiam.yui.common.authority.access.plan;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.authority.AccessEntry;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Entries of two conditions written by roles laid over one another. Discord lets a member in by any one role, so an
 * entry such as {@code write} for {@code [ { language: ru }, { onboarding:verified: true } ]} has no role of its own.
 * Where another entry of the channel, written by roles, asks for one of its conditions alone and lets members see the
 * channel, such as {@code read} for {@code [ { language: ru } ]}, the entry's other condition gets a role overwrite of
 * what the entry gives beyond that one, without seeing the channel or connecting: what it gives only counts for a
 * member who sees the channel, which takes the first condition's role, so holding both lets in as far as the entry.
 *
 * <p>A layer is laid only where it lets in no one further than their entries: no entry for everyone lets everyone see
 * the channel, every other entry that lets members see it gives at least what the layer gives, no entry written by
 * roles denies any of it, and the entry denies nothing itself. Everything else stays per member.</p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Layers {
	/**
	 * What a layer never gives, since seeing the channel and joining it is the other entry's alone.
	 */
	private static final Set<Permission> ENTRY = EnumSet.of(Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT);

	/**
	 * @param entries    the channel's entries
	 * @param conditions by entry, the roles of each of its conditions, empty when not every condition has roles
	 * @param byRoles    the entries written by roles, by their place
	 * @return by the place of each entry laid over another, its layer
	 */
	static @NotNull Map<Integer, Layer> of(@NotNull List<AccessEntry> entries, @NotNull List<Optional<List<Set<Long>>>> conditions,
										   @NotNull List<Integer> byRoles) {
		Map<Integer, Layer> layers = new LinkedHashMap<>();
		for (int index = 0; index < entries.size(); index++) {
			if (byRoles.contains(index)) continue;

			Optional<Layer> layer = layer(entries, conditions, byRoles, index);
			if (layer.isPresent()) layers.put(index, layer.get());
		}

		return layers;
	}

	// The layer of one entry over the first entry written by roles it can stand on.
	private static Optional<Layer> layer(List<AccessEntry> entries, List<Optional<List<Set<Long>>>> conditions, List<Integer> byRoles,
										 int index) {
		AccessEntry entry = entries.get(index);
		List<Set<Long>> own = conditions.get(index).orElse(List.of());
		if (entry.isForEveryone() || !entry.getDeny().isEmpty() || own.size() != 2) return Optional.empty();

		for (int base : byRoles) {
			List<Set<Long>> under = conditions.get(base).orElse(List.of());
			if (under.size() != 1 || !entries.get(base).allowed().contains(Permission.VIEW_CHANNEL)) continue;

			int shared = own.indexOf(under.getFirst());
			if (shared < 0) continue;

			EnumSet<Permission> grant = EnumSet.noneOf(Permission.class);
			grant.addAll(entry.allowed());
			grant.removeAll(entries.get(base).allowed());
			grant.removeAll(ENTRY);
			if (lets(entries, byRoles, index, base, grant)) return Optional.of(new Layer(own.get(1 - shared), grant));
		}

		return Optional.empty();
	}

	// Whether the layer lets in no one further: who sees the channel by another entry has what it gives already, and no
	// entry written by roles denies it, as Discord lets a role's allow win over another's deny.
	private static boolean lets(List<AccessEntry> entries, List<Integer> byRoles, int layered, int base, Set<Permission> grant) {
		for (int other = 0; other < entries.size(); other++) {
			AccessEntry entry = entries.get(other);
			if (entry.isForEveryone() && entry.allowed().contains(Permission.VIEW_CHANNEL)) return false;
			if (byRoles.contains(other) && entry.getDeny().stream().anyMatch(grant::contains)) return false;
			if (other == layered || other == base || !entry.allowed().contains(Permission.VIEW_CHANNEL)) continue;
			if (!entry.allowed().containsAll(grant)) return false;
		}

		return true;
	}

	/**
	 * An entry laid over another: the roles of its other condition, and what their overwrite gives.
	 */
	@Value
	static class Layer {
		/**
		 * The roles of the entry's condition the other entry does not ask for, holding any of which, with the other
		 * entry's role, lets in as far as the entry.
		 */
		@NotNull Set<Long> roles;

		/**
		 * What the entry gives beyond the other one, never seeing the channel nor connecting to it.
		 */
		@NotNull Set<Permission> grant;
	}
}
