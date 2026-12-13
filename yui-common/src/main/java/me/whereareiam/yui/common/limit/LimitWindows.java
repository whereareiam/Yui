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
 * The rule of a limit's window: it starts with a take, counts what is taken until it ends, and allows no take once
 * the limit's amount is taken, until then. The take that reaches the amount counts whole, even past it.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class LimitWindows {
	/**
	 * @param window the subject's window, or none
	 * @return whether a take is allowed now, or until when it is not
	 */
	static @NotNull Allowance allowance(@NotNull Limit limit, @Nullable Window window, @NotNull Instant now) {
		if (window == null || ended(window, now) || window.getTaken() < limit.getAmount()) return new Allowance.Allowed();

		return new Allowance.Waiting(window.getEndsAt());
	}

	/**
	 * @param window the subject's window, or none
	 * @param amount how much is taken
	 * @return the window with the amount taken: the same one while it lasts, else a new one from now
	 */
	static @NotNull Window taken(@NotNull Limit limit, @Nullable Window window, long amount, @NotNull Instant now) {
		if (window == null || ended(window, now)) return new Window(now.plus(limit.getWindow()), amount);

		return new Window(window.getEndsAt(), window.getTaken() + amount);
	}

	/**
	 * @return whether the window ended by the moment
	 */
	static boolean ended(@NotNull Window window, @NotNull Instant now) {
		return !window.getEndsAt().isAfter(now);
	}
}
