package me.whereareiam.yui.common.update.check;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Pattern;

/**
 * Reads the version text a build wrote, Yui's or a plugin's, into the {@link VersionKind} the updater chooses by: the
 * one place that looks at the words of a version.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VersionMapper {
	/** The version of a build made on a developer's machine. */
	private static final String LOCAL_VERSION = "dev";

	/** {@code 1.2.3} or {@code 1.2.3-RC1}. */
	private static final Pattern RELEASE = Pattern.compile("\\d+\\.\\d+\\.\\d+(?:-[0-9A-Za-z.-]+)?");

	/**
	 * Tells what kind of build a version names.
	 *
	 * @param version the version as its build wrote it
	 * @return the kind of build
	 */
	public static @NotNull VersionKind kindOf(@NotNull String version) {
		if (LOCAL_VERSION.equalsIgnoreCase(version)) return VersionKind.LOCAL;

		return isReleaseVersion(version) ? VersionKind.RELEASE : VersionKind.BRANCH;
	}

	static boolean isReleaseVersion(@NotNull String version) {
		return RELEASE.matcher(version).matches();
	}
}
