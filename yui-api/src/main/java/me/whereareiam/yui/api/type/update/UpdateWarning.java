package me.whereareiam.yui.api.type.update;

/**
 * What the updater posts a warning about, as an audit entry of category {@code system}.
 */
public enum UpdateWarning {
	/**
	 * A newer release is available.
	 */
	UPDATES,

	/**
	 * Yui runs a development build, not a release.
	 */
	DEV_BUILDS
}
