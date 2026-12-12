package me.whereareiam.yui.adapter.command.permission;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;

/**
 * The conditions of a {@code requires:} line that can come down to Discord permissions alone, by the word a line
 * names them with.
 */
@RequiredArgsConstructor
enum ReducibleCondition {
	/**
	 * {@code permission: MANAGE_SERVER}: the listed Discord permissions.
	 */
	PERMISSION("permission"),

	/**
	 * {@code audience: operator}: whatever the audience's own lines come down to.
	 */
	AUDIENCE("audience");

	private final @NotNull String word;

	/**
	 * @param word the name of a line's condition, such as {@code permission}
	 * @return the condition, or empty when it cannot come down to Discord permissions
	 */
	static @NotNull Optional<ReducibleCondition> of(@NotNull String word) {
		return Arrays.stream(values()).filter(condition -> condition.word.equals(word)).findFirst();
	}
}
