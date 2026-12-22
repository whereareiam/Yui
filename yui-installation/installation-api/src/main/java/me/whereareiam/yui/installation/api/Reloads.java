package me.whereareiam.yui.installation.api;

/**
 * Reloads a server: its files and everything built on them, in Yui and in its running plugins.
 */
public interface Reloads {
	/**
	 * Reloads everything, one after another. What fails is logged, and the rest still reloads.
	 */
	void all();
}
