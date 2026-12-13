package me.whereareiam.yui.api.dialog;

/**
 * A {@link HostedDialog} that {@link DialogService#host} opened, for its owner to end it before its user is done, such
 * as when the journey it is part of is cancelled.
 */
public interface DialogHandle {
	/**
	 * Ends the dialog: its buttons and menus stop working, and its message stays as it is, for its owner to draw over.
	 * Ending one that is over already does nothing.
	 */
	void end();
}
