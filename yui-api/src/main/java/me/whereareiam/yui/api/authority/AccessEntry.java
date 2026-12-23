package me.whereareiam.yui.api.authority;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * One line of a channel's access: the members its {@code requires:} list lets in get its level, and what {@code allow}
 * adds and {@code deny} takes away, by Discord's permission names as JDA writes them ({@code MESSAGE_MANAGE}). A member
 * several entries let in gets all they allow; a permission one of them denies is denied. An entry without
 * {@code requires:} is for everyone: it becomes the channel's {@code @everyone} overwrite, not one per member.
 *
 * <pre>{@code
 * - level: write
 *   requires:
 *     - language: ru
 *     - arcadeya-products:owns: [socialismus]
 * - level: read
 *   requires: [ { audience: moderator } ]
 *   allow: [MESSAGE_MANAGE]
 * }</pre>
 */
@Getter
@ToString
@EqualsAndHashCode
public final class AccessEntry {
	/**
	 * The level its members get; without one, only {@link #allow} and {@link #deny}.
	 */
	private final @Nullable AccessLevel level;

	/**
	 * Who it is for; an empty list is everyone.
	 */
	private final @NotNull Requirements requires;

	/**
	 * Permissions its members get beyond the level.
	 */
	private final @NotNull Set<Permission> allow;

	/**
	 * Permissions its members are denied.
	 */
	private final @NotNull Set<Permission> deny;

	@JsonCreator
	public AccessEntry(
			@JsonProperty("level") @Nullable AccessLevel level,
			@JsonProperty("requires") @Nullable Requirements requires,
			@JsonProperty("allow") @Nullable Collection<Permission> allow,
			@JsonProperty("deny") @Nullable Collection<Permission> deny
	) {
		this.level = level;
		this.requires = Objects.requireNonNullElseGet(requires, Requirements::none);
		this.allow = permissions(allow);
		this.deny = permissions(deny);
	}

	/**
	 * @return what its members are allowed: the level's permissions and {@link #allow}
	 */
	public @NotNull Set<Permission> allowed() {
		EnumSet<Permission> allowed = EnumSet.noneOf(Permission.class);
		if (level != null) allowed.addAll(level.getPermissions());
		allowed.addAll(allow);

		return Collections.unmodifiableSet(allowed);
	}

	/**
	 * @return whether it is for everyone, having no {@code requires:}
	 */
	public boolean isForEveryone() {
		return requires.getConditions().items().isEmpty();
	}

	private static Set<Permission> permissions(@Nullable Collection<Permission> given) {
		if (given == null || given.isEmpty()) return Set.of();

		return Collections.unmodifiableSet(EnumSet.copyOf(given));
	}
}
