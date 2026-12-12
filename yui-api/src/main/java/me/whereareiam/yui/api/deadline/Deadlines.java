package me.whereareiam.yui.api.deadline;

import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Optional;

/**
 * Yui's stored deadlines, by key: set one, push it back, call it off. They are kept in Yui's database, where it has
 * one, so a deadline outlives a restart; one that passed while Yui was away runs once Yui has started.
 *
 * <pre>{@code
 * deadlines.set(new Deadline("rooms:idle.123", "rooms:close-idle", "123", clock.instant().plus(idle)));
 * deadlines.touch("rooms:idle.123", clock.instant().plus(idle));
 * deadlines.cancel("rooms:idle.123");
 * }</pre>
 *
 * <p>A plugin's own {@code Deadlines} qualifies a key and an action without an id with the plugin's.</p>
 */
public interface Deadlines {
	/**
	 * Sets a deadline, in place of the one with its key.
	 *
	 * @param deadline the deadline
	 */
	void set(@NotNull Deadline deadline);

	/**
	 * Moves a deadline that is set to another time, such as later after activity.
	 *
	 * @param key   the deadline's key
	 * @param dueAt when it passes now
	 * @return false when no deadline has the key
	 */
	boolean touch(@NotNull String key, @NotNull Instant dueAt);

	/**
	 * Calls a deadline off.
	 *
	 * @param key the deadline's key
	 * @return false when no deadline had the key
	 */
	boolean cancel(@NotNull String key);

	/**
	 * @param key a deadline's key
	 * @return the deadline, while it is set
	 */
	@NotNull Optional<Deadline> find(@NotNull String key);
}
