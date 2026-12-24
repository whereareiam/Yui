package me.whereareiam.yui.onboarding.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import me.whereareiam.yui.onboarding.type.EarlierMembers;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * {@code plugins/onboarding/settings.yml}: when onboarding starts, what happens to the members who were there before and
 * never finished, which steps are asked and whom, how a member who stops answering is followed up, where a newly verified
 * member is welcomed, and the embeds the messages are drawn with. A part of its own is read through the constructor marked
 * {@code @JsonCreator}; the one without parameters holds its defaults.
 *
 * <pre>{@code
 * triggers:
 *   member-join: true
 *   member-cleared: true
 * earlier-members: ask-once
 * steps:
 *   - group: profile
 *     steps: [languages, interests]
 * follow-up:
 *   reminders: [12h]
 *   deadline:
 *     enabled: true
 *     after: 1d
 *     action: kick
 * welcome:
 *   channel: chat
 *   languages:
 *     de: chat-de
 *     ru: chat-ru
 * embeds:
 *   end: success
 *   welcome: { extends: info, thumbnail: "https://example.org/hello.png" }
 * }</pre>
 */
@Getter
@Builder
@Jacksonized
@AllArgsConstructor
public class OnboardingSettings {
	@Builder.Default
	private final @NotNull Triggers triggers = new Triggers();

	/**
	 * What happens to the members who were there before and never finished.
	 */
	@Builder.Default
	@JsonProperty("earlier-members")
	private final @NotNull EarlierMembers earlierMembers = EarlierMembers.ASK_ONCE;

	/**
	 * What is asked between the first step and the last, in this order. Without it, only the other languages.
	 */
	@Builder.Default
	private final @NotNull StepGroups steps =
			new StepGroups(List.of(new StepGroup("profile", List.of(ListedStep.of("languages")))));

	/**
	 * What happens to a member who stops answering.
	 */
	@Builder.Default
	@JsonProperty("follow-up")
	private final @NotNull FollowUp followUp = new FollowUp();

	/**
	 * Where a member who finished onboarding is welcomed in public.
	 */
	@Builder.Default
	private final @NotNull Welcome welcome = new Welcome();

	@Builder.Default
	private final @NotNull MessageEmbeds embeds = new MessageEmbeds();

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

	/**
	 * The embed each message is drawn with: one of {@code style/embeds.yml} by name, or one written in place. The texts
	 * of {@code messages/<locale>/} are shown where the embed has none of its own.
	 */
	@Getter
	public static class MessageEmbeds {
		/**
		 * The first step, where the member picks their language.
		 */
		private final @NotNull Embed start;

		/**
		 * The step that asks which other languages the member speaks.
		 */
		private final @NotNull Embed languages;

		/**
		 * The last message of the conversation.
		 */
		private final @NotNull Embed end;

		/**
		 * The public welcome.
		 */
		private final @NotNull Embed welcome;

		public MessageEmbeds() {
			this(Embed.of("primary"), Embed.of("primary"), Embed.of("success"), Embed.of("info"));
		}

		@JsonCreator
		public MessageEmbeds(
				@JsonProperty("start") @NotNull Embed start,
				@JsonProperty("languages") @NotNull Embed languages,
				@JsonProperty("end") @NotNull Embed end,
				@JsonProperty("welcome") @NotNull Embed welcome
		) {
			this.start = start;
			this.languages = languages;
			this.end = end;
			this.welcome = welcome;
		}
	}
}
