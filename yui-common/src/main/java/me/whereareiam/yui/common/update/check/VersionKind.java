package me.whereareiam.yui.common.update.check;

/**
 * What kind of build a version names, which decides how the updater checks it. {@link VersionMapper} reads it from
 * the version's text.
 */
public enum VersionKind {
	/** A build made on a developer's machine, version {@code dev}: there is nothing to compare it with. */
	LOCAL,

	/** A build of a branch, {@code <branch>-<commit>}: compared with the latest commits of the branch. */
	BRANCH,

	/** A release, {@code x.y.z} with an optional suffix: compared with the latest release. */
	RELEASE
}
