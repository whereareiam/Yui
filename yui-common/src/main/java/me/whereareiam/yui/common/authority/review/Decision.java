package me.whereareiam.yui.common.authority.review;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;

/**
 * What an operator decided about a waiting change, and the value of its option in the review's menu.
 */
@Getter
@RequiredArgsConstructor
enum Decision {
	/**
	 * Do it.
	 */
	CONFIRM("confirm"),

	/**
	 * Leave it as it is, and stop keeping it.
	 */
	DECLINE("decline"),

	/**
	 * Let it wait.
	 */
	LATER("later");

	private final @NotNull String value;

	/**
	 * @return the decision of a menu option's value
	 */
	static @NotNull Optional<Decision> of(@NotNull String value) {
		return Arrays.stream(values()).filter(decision -> decision.value.equals(value)).findFirst();
	}
}
