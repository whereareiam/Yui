package me.whereareiam.yui.api.model.update;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.Nullable;

/**
 * Configuration for update checking.
 * Specifies different sources for release and development builds.
 */
@Value
@Builder
@Jacksonized
@AllArgsConstructor
public class UpdateConfiguration {
	/**
	 * Update source for release builds.
	 * Typically checks tagged releases from the provider.
	 */
	@Nullable UpdateSource release;

	/**
	 * Update source for development builds.
	 * Typically checks commits or development versions.
	 */
	@Nullable UpdateSource dev;
}
