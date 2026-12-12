package me.whereareiam.yui.common.role;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;

/**
 * A role one change gave or took, and why: the fact and the value it stands for.
 */
@Getter
@RequiredArgsConstructor
final class RoleChange {
	private final @NotNull Role role;
	private final boolean given;
	private final @NotNull String reason;
}
