package me.whereareiam.yui.onboarding.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.onboarding.type.EarlierMembers;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * One group of {@code steps}: the steps a member takes one after the other, whom they are asked, and what happens to the
 * members who were verified before.
 *
 * <pre>{@code
 * - group: accounts
 *   earlier-members: ask-once
 *   when: [ { language: [ru, de] } ]
 *   steps: [links]
 * }</pre>
 */
@Getter
public class StepGroup {
	/**
	 * The group's name, which the log and problems with the file tell it by.
	 */
	private final @NotNull String group;

	/**
	 * What happens to the verified members who never saw one of the steps.
	 */
	@JsonProperty("earlier-members")
	private final @NotNull EarlierMembers earlierMembers;

	/**
	 * Whom the steps are asked, checked as each of them comes up; everyone without conditions.
	 */
	private final @Nullable Requirements when;

	/**
	 * The steps, in the order they are asked.
	 */
	private final @NotNull List<ListedStep> steps;

	/**
	 * A group everyone is asked, and whose steps the members verified before are not asked.
	 */
	public StepGroup(@NotNull String group, @NotNull List<ListedStep> steps) {
		this(group, null, null, steps);
	}

	@JsonCreator
	public StepGroup(
			@JsonProperty("group") @Nullable String group,
			@JsonProperty("earlier-members") @Nullable EarlierMembers earlierMembers,
			@JsonProperty("when") @Nullable Requirements when,
			@JsonProperty("steps") @Nullable List<ListedStep> steps
	) {
		if (group == null || group.isBlank()) throw new IllegalArgumentException("a group of steps has no name; write group: <name>");

		this.group = group;
		this.earlierMembers = Objects.requireNonNullElse(earlierMembers, EarlierMembers.LEAVE);
		this.when = when;
		this.steps = steps == null ? List.of() : List.copyOf(steps);
	}
}
