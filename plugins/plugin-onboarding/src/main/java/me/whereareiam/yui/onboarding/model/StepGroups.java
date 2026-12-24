package me.whereareiam.yui.onboarding.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * {@code steps} of {@code settings.yml}: the groups of steps between the first and the last, in the order they are taken.
 *
 * <pre>{@code
 * steps:
 *   - group: profile
 *     steps: [languages, interests]
 * }</pre>
 */
public final class StepGroups {
	private final @NotNull List<StepGroup> groups;

	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public StepGroups(@NotNull List<StepGroup> groups) {
		this.groups = List.copyOf(groups);
	}

	/**
	 * @return the groups, in the file's order
	 */
	@JsonValue
	public @NotNull List<StepGroup> all() {
		return groups;
	}
}
