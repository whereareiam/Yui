package me.whereareiam.yui.onboarding.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code plugins/onboarding/settings.yml}: when onboarding starts, how long a member has to finish it and what
 * happens after, and the role a verified member holds. Yui reads the file through the constructors marked
 * {@code @JsonCreator}; the constructors without parameters hold the defaults.
 *
 * <pre>{@code
 * triggers:
 *   member-join: true
 *   startup: true
 *   member-cleared: true
 * deadline:
 *   enabled: true
 *   after: 1d
 *   action: kick
 * verified-role: "123456789012345678"
 * }</pre>
 */
@Getter
public class OnboardingSettings {
	private final @NotNull Triggers triggers;
	private final @NotNull Deadline deadline;

	/**
	 * The role a verified member holds; without one, members are verified and hold nothing.
	 */
	@JsonProperty("verified-role")
	private final @Nullable String verifiedRole;

	public OnboardingSettings() {
		this(new Triggers(), new Deadline(), null);
	}

	@JsonCreator
	public OnboardingSettings(
			@JsonProperty("triggers") @NotNull Triggers triggers,
			@JsonProperty("deadline") @NotNull Deadline deadline,
			@JsonProperty("verified-role") @Nullable String verifiedRole
	) {
		this.triggers = triggers;
		this.deadline = deadline;
		this.verifiedRole = verifiedRole;
	}

	/**
	 * The events that start onboarding for a member who is not verified.
	 */
	@Getter
	public static class Triggers {
		/**
		 * A member joins the guild.
		 */
		@JsonProperty("member-join")
		private final boolean memberJoin;

		/**
		 * Onboarding starts, for every member of the guild.
		 */
		private final boolean startup;

		/**
		 * A member's profile is cleared ({@code /clear}): they are no longer verified and verify again.
		 */
		@JsonProperty("member-cleared")
		private final boolean memberCleared;

		public Triggers() {
			this(true, true, true);
		}

		@JsonCreator
		public Triggers(
				@JsonProperty("member-join") boolean memberJoin,
				@JsonProperty("startup") boolean startup,
				@JsonProperty("member-cleared") boolean memberCleared
		) {
			this.memberJoin = memberJoin;
			this.startup = startup;
			this.memberCleared = memberCleared;
		}
	}

	/**
	 * How long a member has to finish, and what happens after.
	 */
	@Getter
	public static class Deadline {
		private final boolean enabled;
		private final @NotNull Duration after;
		private final @NotNull DeadlineAction action;

		public Deadline() {
			this(true, Duration.ofDays(1), DeadlineAction.KICK);
		}

		@JsonCreator
		public Deadline(
				@JsonProperty("enabled") boolean enabled,
				@JsonProperty("after") @NotNull Duration after,
				@JsonProperty("action") @NotNull DeadlineAction action
		) {
			this.enabled = enabled;
			this.after = after;
			this.action = action;
		}
	}
}
