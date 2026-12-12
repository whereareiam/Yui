package me.whereareiam.yui.api.update;

import me.whereareiam.yui.api.model.update.UpdateSource;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.Optional;

/**
 * Provides update information from various sources.
 * Implementations can check for updates from GitHub, custom CDNs, or any other source.
 */
public interface UpdateProvider {
	/**
	 * Gets the unique identifier for this provider.
	 *
	 * @return the provider ID (e.g., "github", "custom-cdn")
	 */
	@NotNull String getId();

	/**
	 * Fetches the latest version from the update source.
	 *
	 * @param source the update source configuration
	 * @return the latest version string, or empty if not available
	 * @throws IOException if an error occurs while fetching the update
	 */
	@NotNull Optional<String> fetchLatest(@NotNull UpdateSource source) throws IOException;

	/**
	 * Fetches the version of the newest pre-release, such as a development build {@code 1.2.1-dev.3+a92e014}, which a
	 * development build is compared with.
	 *
	 * @param source the update source configuration
	 * @return the newest pre-release's version, or empty if there is none
	 * @throws IOException if an error occurs while fetching it
	 */
	@NotNull Optional<String> fetchLatestPreRelease(@NotNull UpdateSource source) throws IOException;
}
