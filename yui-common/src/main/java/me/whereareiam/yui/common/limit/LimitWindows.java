package me.whereareiam.yui.common.limit;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.limit.Allowance;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.persistence.core.LimitPersistence.Window;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * The rule of a limit's window: it starts with a use, counts the uses until it ends, and allows none past the limit's
 * number until then.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class LimitWindows {
	/**
	 * @param window the subject's window, or none
	 * @return whether a use is allowed now, or until when it is not
	 */
	static @NotNull Allowance allowance(@NotNull Limit limit, @Nullable Window window, @NotNull Instant now) {
		if (window == null || ended(window, now) || window.getUses() < limit.getUses()) return new Allowance.Allowed();

		return new Allowance.Waiting(window.getEndsAt());
	}

	/**
	 * @param window the subject's window, or none
	 * @return the window with one more use: the same one while it lasts, else a new one from now
	 */
	static @NotNull Window used(@NotNull Limit limit, @Nullable Window window, @NotNull Instant now) {
		if (window == null || ended(window, now)) return new Window(now.plus(limit.getWindow()), 1);

		return new Window(window.getEndsAt(), window.getUses() + 1);
	}

	/**
	 * @return whether the window ended by the moment
	 */
	static boolean ended(@NotNull Window window, @NotNull Instant now) {
		return !window.getEndsAt().isAfter(now);
	}
}
