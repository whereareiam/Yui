package me.whereareiam.yui.onboarding.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.onboarding.api.type.EarlierMembers;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * {@code plugins/onboarding/settings.yml}: when onboarding starts, what happens to the members who were there before and
 * never finished, how a member who stops answering is followed up, the role a verified member holds, and where a newly
 * verified member is welcomed. Yui reads
 * the file through the constructors marked {@code @JsonCreator}; the constructors without parameters hold the defaults.
 *
 * <pre>{@code
 * triggers:
 *   member-join: true
 *   member-cleared: true
 * earlier-members: ask-once
 * follow-up:
 *   reminders: [12h]
 *   deadline:
 *     enabled: true
 *     after: 1d
 *     action: kick
 * verified-role: verified
 * welcome:
 *   channel: chat
 *   languages:
 *     de: chat-de
 *     ru: chat-ru
 * }</pre>
 */
@Getter
public class OnboardingSettings {
	private final @NotNull Triggers triggers;

	/**
	 * What happens to the members who were there before and never finished.
	 */
	@JsonProperty("earlier-members")
	private final @NotNull EarlierMembers earlierMembers;

	/**
	 * What happens to a member who stops answering.
	 */
	@JsonProperty("follow-up")
	private final @NotNull FollowUp followUp;

	/**
	 * The role a verified member holds, an Atlas name or an id; without one, members are verified and hold nothing.
	 */
	@JsonProperty("verified-role")
	private final @Nullable RoleRef verifiedRole;

	/**
	 * Where a member who finished onboarding is welcomed in public.
	 */
	private final @NotNull Welcome welcome;

	public OnboardingSettings() {
		this(new Triggers(), EarlierMembers.ASK_ONCE, new FollowUp(), null, new Welcome());
	}

	@JsonCreator
	public OnboardingSettings(
			@JsonProperty("triggers") @NotNull Triggers triggers,
			@JsonProperty("earlier-members") @NotNull EarlierMembers earlierMembers,
			@JsonProperty("follow-up") @NotNull FollowUp followUp,
			@JsonProperty("verified-role") @Nullable RoleRef verifiedRole,
			@JsonProperty("welcome") @NotNull Welcome welcome
	) {
		this.triggers = triggers;
		this.earlierMembers = earlierMembers;
		this.followUp = followUp;
		this.verifiedRole = verifiedRole;
		this.welcome = welcome;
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
		 * A member's profile is cleared ({@code /clear}): they are no longer verified and verify again.
		 */
		@JsonProperty("member-cleared")
		private final boolean memberCleared;

		public Triggers() {
			this(true, true);
		}

		@JsonCreator
		public Triggers(
				@JsonProperty("member-join") boolean memberJoin,
				@JsonProperty("member-cleared") boolean memberCleared
		) {
			this.memberJoin = memberJoin;
			this.memberCleared = memberCleared;
		}
	}

	/**
	 * A member who stops answering: reminded after each quiet time, then met by the deadline, when their conversation
	 * closes. Each counts from the last message or click in the member's conversation, and both outlive a restart.
	 */
	@Getter
	public static class FollowUp {
		/**
		 * How long after the last message or click each reminder is posted in the member's conversation, in order.
		 */
		private final @NotNull List<Duration> reminders;

		private final @NotNull Deadline deadline;

		public FollowUp() {
			this(List.of(Duration.ofHours(12)), new Deadline());
		}

		@JsonCreator
		public FollowUp(
				@JsonProperty("reminders") @NotNull List<Duration> reminders,
				@JsonProperty("deadline") @NotNull Deadline deadline
		) {
			this.reminders = reminders.stream().sorted(Comparator.comparingLong(Duration::getSeconds)).toList();
			this.deadline = deadline;
		}
	}

	/**
	 * How long after the last message or click a member has to go on, and what happens after.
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

	/**
	 * Where a member who finished onboarding is welcomed: in the channel of their primary language, else in
	 * {@code channel}; with neither, nowhere. A member whose onboarding began as one of an earlier member is welcomed only
	 * with {@code earlier-members}.
	 */
	@Getter
	public static class Welcome {
		/**
		 * The channel of members whose language has none of its own, an Atlas name or an id.
		 */
		private final @Nullable ChannelRef channel;

		/**
		 * The channel of each language's members, by Discord locale.
		 */
		private final @NotNull Map<DiscordLocale, ChannelRef> languages;

		/**
		 * Whether a member whose onboarding began as one of an earlier member is welcomed too.
		 */
		@JsonProperty("earlier-members")
		private final boolean earlierMembers;

		public Welcome() {
			this(null, Map.of(), false);
		}

		@JsonCreator
		public Welcome(
				@JsonProperty("channel") @Nullable ChannelRef channel,
				@JsonProperty("languages") @NotNull Map<DiscordLocale, ChannelRef> languages,
				@JsonProperty("earlier-members") boolean earlierMembers
		) {
			this.channel = channel;
			this.languages = Map.copyOf(languages);
			this.earlierMembers = earlierMembers;
		}
	}
}
