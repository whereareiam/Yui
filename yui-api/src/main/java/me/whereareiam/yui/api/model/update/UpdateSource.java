package me.whereareiam.yui.api.model.update;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.Nullable;

/**
 * Represents a source for update information.
 * Contains the provider identifier and the project/resource ID.
 */
@Value
@Builder
@Jacksonized
@AllArgsConstructor
public class UpdateSource {
	/**
	 * The provider ID (e.g., "github", "custom-cdn").
	 * Must match a registered UpdateProvider's getId() value.
	 */
	@Nullable String provider;

	/**
	 * The project or resource identifier specific to the provider.
	 * For GitHub: "owner/repository"
	 * For custom providers: any identifier the provider understands
	 */
	@Nullable String id;
}
