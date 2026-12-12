package me.whereareiam.yui.api.event;

/**
 * An event whose listeners may stop what it announces: Yui publishes it before acting and does not act when a
 * listener cancelled it, as with a member's language about to change.
 */
public interface Cancellable {
	boolean isCancelled();

	void setCancelled(boolean cancelled);
}
