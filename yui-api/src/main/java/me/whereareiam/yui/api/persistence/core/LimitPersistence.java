package me.whereareiam.yui.api.persistence.core;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Optional;

/**
 * Keeps the windows of stored limits, so a cooldown or quota survives a restart: per bucket and subject, when the
 * window ends and how many uses it counted.
 */
public interface LimitPersistence {
	/**
	 * @param bucket  the limit's bucket
	 * @param subject a member's or channel's id
	 * @return the window kept for them, which may have ended
	 */
	@NotNull Optional<Window> find(@NotNull String bucket, long subject);

	/**
	 * Keeps a window, in place of the one before.
	 *
	 * @param bucket  the limit's bucket
	 * @param subject a member's or channel's id
	 * @param window  the window
	 */
	void save(@NotNull String bucket, long subject, @NotNull Window window);

	/**
	 * Forgets every window that ended by the moment.
	 *
	 * @param now the moment it is
	 * @return how many it forgot
	 */
	int prune(@NotNull Instant now);

	/**
	 * One window of a limit: when it ends and how many uses it counted.
	 */
	@Value
	class Window {
		@NotNull Instant endsAt;
		int uses;
	}
}
