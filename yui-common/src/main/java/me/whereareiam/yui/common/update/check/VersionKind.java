package me.whereareiam.yui.common.update.check;

/**
 * What a build's version says it is, which decides what it is compared with.
 */
public enum VersionKind {
	/** A release, {@code 1.2.3}: compared with the latest release. */
	RELEASE,

	/**
	 * A pre-release, a development build ({@code 1.2.1-dev.3+a92e014}) among them, also one made on a developer's
	 * machine: compared with the newest pre-release.
	 */
	PRE_RELEASE,

	/** A version that is not semantic: nothing it could be compared with. */
	UNVERSIONED
}
