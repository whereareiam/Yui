package me.whereareiam.yui.common.authority.access.plan;

import lombok.Value;
import me.whereareiam.yui.api.authority.AccessEntry;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/**
 * A permission overwrite on a channel, a member's or a role's: what it allows and what it denies.
 */
@Value
public class Overwrite {
	/**
	 * Allows and denies nothing.
	 */
	public static final Overwrite NONE = new Overwrite(Set.of(), Set.of());

	/**
	 * The permissions allowed.
	 */
	@NotNull Set<Permission> allow;

	/**
	 * The permissions denied.
	 */
	@NotNull Set<Permission> deny;

	public Overwrite(@NotNull Set<Permission> allow, @NotNull Set<Permission> deny) {
		this.allow = Collections.unmodifiableSet(copy(allow));
		this.deny = Collections.unmodifiableSet(copy(deny));
	}

	/**
	 * The overwrite of a member, or of a role, the given entries let in: all they allow, less what any of them denies.
	 *
	 * @param matched the entries that let the member in
	 * @return the overwrite, empty when no entry lets them in
	 */
	public static @NotNull Optional<Overwrite> of(@NotNull Collection<AccessEntry> matched) {
		if (matched.isEmpty()) return Optional.empty();

		EnumSet<Permission> allow = EnumSet.noneOf(Permission.class);
		EnumSet<Permission> deny = EnumSet.noneOf(Permission.class);
		for (AccessEntry entry : matched) {
			allow.addAll(entry.allowed());
			deny.addAll(entry.getDeny());
		}
		allow.removeAll(deny);

		return Optional.of(new Overwrite(allow, deny));
	}

	/**
	 * One overwrite of several, such as a role's that more than one entry is written by: all they allow, less what any of
	 * them denies.
	 *
	 * @param overwrites the overwrites
	 * @return the overwrite, empty when there is none
	 */
	public static @NotNull Optional<Overwrite> combined(@NotNull Collection<Overwrite> overwrites) {
		if (overwrites.isEmpty()) return Optional.empty();

		EnumSet<Permission> allow = EnumSet.noneOf(Permission.class);
		EnumSet<Permission> deny = EnumSet.noneOf(Permission.class);
		for (Overwrite overwrite : overwrites) {
			allow.addAll(overwrite.getAllow());
			deny.addAll(overwrite.getDeny());
		}
		allow.removeAll(deny);

		return Optional.of(new Overwrite(allow, deny));
	}

	private static EnumSet<Permission> copy(Set<Permission> permissions) {
		return permissions.isEmpty() ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(permissions);
	}
}
