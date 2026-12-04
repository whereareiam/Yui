package me.whereareiam.yui.common.update.check;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.chassis.model.Version;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Reads the version text a build wrote, Yui's or a plugin's, as a semantic version: the one place that reads the
 * words of a version.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class VersionMapper {
	/**
	 * Tells what kind of build a version names.
	 *
	 * @param version the version as its build wrote it
	 * @return the kind of build
	 */
	public static @NotNull VersionKind kindOf(@NotNull String version) {
		return parse(version)
				.map(parsed -> parsed.isPreRelease() ? VersionKind.PRE_RELEASE : VersionKind.RELEASE)
				.orElse(VersionKind.UNVERSIONED);
	}

	/**
	 * @param version a version as a build or a source wrote it, {@code 1.2.3} or {@code v1.2.3}
	 * @return the version, or empty when it is not semantic
	 */
	static @NotNull Optional<Version> parse(@NotNull String version) {
		try {
			return Optional.of(Version.parse(version));
		} catch (IllegalArgumentException notSemantic) {
			return Optional.empty();
		}
	}
}
