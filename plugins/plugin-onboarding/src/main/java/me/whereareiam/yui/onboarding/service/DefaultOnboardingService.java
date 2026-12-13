package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.step.WelcomeStep;
import me.whereareiam.yui.onboarding.message.GeneratedSettingsMessages;
import me.whereareiam.yui.onboarding.message.SettingsMessages;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.UserSnowflake;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Starts onboarding: a verified or onboarding member is left alone, anyone else gets a
 * conversation and the journey. Every member it starts for is recorded as asked, and one past the deadline meets its
 * action. A verified member can be asked some steps again, and a step once of every earlier member.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultOnboardingService implements OnboardingService {
	private static final SettingsMessages MESSAGES = new GeneratedSettingsMessages();

	private final VerifiedMembers verified;
	private final OnboardingJourneys journeys;
	private final OnboardingAudit audit;
	private final AskedSteps steps;
	private final ObjectProvider<OnboardingSettings> onboarding;
	private final TextService texts;
	private final HomeGuild home;

	@Override
	public boolean isVerified(long member) {
		return verified.isVerified(member);
	}

	@Override
	public @NotNull CompletableFuture<Start> start(long member, @Nullable Long initiator) {
		return home.member(member)
				.thenCompose(found -> start(found, initiator))
				.exceptionally(error -> Start.REFUSED);
	}

	@Override
	public @NotNull CompletableFuture<Start> ask(long member, @NotNull Set<String> asked) {
		if (asked.isEmpty()) throw new IllegalArgumentException("No steps to ask " + member);
		if (!verified.isVerified(member)) return start(member, null);

		Guild guild = home.guild();
		if (guild == null) return CompletableFuture.completedFuture(Start.REFUSED);

		return guild.retrieveMemberById(member).submit()
				.thenCompose(found -> {
					if (found.getUser().isBot()) return CompletableFuture.completedFuture(Start.REFUSED);
					if (journeys.isRunning(member)) return CompletableFuture.completedFuture(Start.RUNNING);

					return journeys.start(member, null, Set.copyOf(asked)).thenApply(started -> {
						if (!started) return Start.REFUSED;

						log.info("[Onboarding] Asking {} ({}) the steps {} again", found.getUser().getName(), member, asked);
						return Start.STARTED;
					});
				})
				.exceptionally(error -> Start.REFUSED);
	}

	@Override
	public void askOnce(@NotNull String step) {
		Guild guild = home.guild();
		if (guild == null) return;

		guild.loadMembers()
				.onSuccess(members -> {
					List<Member> earlier = members.stream()
							.filter(member -> !member.getUser().isBot() && verified.isVerified(member.getIdLong()))
							.filter(member -> !steps.wasAsked(member.getIdLong(), step))
							.filter(member -> journeys.position(member.getIdLong()).isEmpty())
							.toList();
					if (!earlier.isEmpty()) log.info("[Onboarding] Asking {} earlier members the step {} once", earlier.size(), step);
					earlier.forEach(member -> ask(member.getIdLong(), Set.of(step)));
				})
				.onError(error -> log.warn("[Onboarding] Could not load the members: {}", error.getMessage()));
	}

	@Override
	public @NotNull CompletableFuture<Boolean> show(long member, @NotNull MessageEditData message) {
		return journeys.show(member, message);
	}

	/**
	 * Starts onboarding once for each member of the guild who is not verified, was never asked, and has no onboarding
	 * waiting to resume.
	 */
	public void askEarlierMembers() {
		Guild guild = home.guild();
		if (guild == null) return;

		guild.loadMembers()
				.onSuccess(members -> {
					List<Member> earlier = members.stream()
							.filter(member -> !member.getUser().isBot() && !verified.isVerified(member.getIdLong()))
							.filter(member -> !steps.wasAsked(member.getIdLong(), WelcomeStep.ID))
							.filter(member -> journeys.position(member.getIdLong()).isEmpty())
							.toList();
					if (!earlier.isEmpty()) log.info("[Onboarding] Asking {} earlier members once, who never finished", earlier.size());
					earlier.forEach(member -> start(member, null).thenAccept(start -> {
						if (start == Start.STARTED) steps.askedAsEarlier(member.getIdLong());
					}));
				})
				.onError(error -> log.warn("[Onboarding] Could not load the members: {}", error.getMessage()));
	}

	/**
	 * The member's onboarding conversation closed: past the deadline, when it waited for the member for that long,
	 * the onboarding {@link #expire}s; closed any other way, it ends.
	 */
	public void closed(long member, @NotNull ConversationClosedEvent.Reason reason) {
		if (reason == ConversationClosedEvent.Reason.IDLE) expire(member);
		else journeys.cancel(member);
	}

	/**
	 * The member's deadline passed: their onboarding ends, the audit trail hears it, and the deadline's action follows.
	 *
	 * @return whether an onboarding ran and ended
	 */
	public boolean expire(long member) {
		if (!journeys.cancel(member)) return false;

		DeadlineAction action = onboarding.getObject().getFollowUp().getDeadline().getAction();
		log.info("[Onboarding] {} passed the deadline without finishing; {}",
				member, action == DeadlineAction.KICK ? "kicking them" : "they stay");

		audit.post(OnboardingAudit.Entry.TIMEOUT, member);
		if (action == DeadlineAction.KICK) kick(member);

		return true;
	}

	/**
	 * The member left: their onboarding ends as abandoned.
	 */
	public void left(long member) {
		if (!journeys.cancel(member)) return;

		log.info("[Onboarding] {} left during onboarding", member);
		audit.post(OnboardingAudit.Entry.ABANDONED, member);
	}

	/**
	 * The member's profile was cleared, and with it that they were verified: their onboarding ends, and starts again
	 * when {@code verify} says so.
	 */
	public void reset(long member, boolean verify) {
		journeys.cancel(member);
		if (verify) start(member, null);
	}

	private CompletableFuture<Start> start(Member member, @Nullable Long initiator) {
		long id = member.getIdLong();
		if (member.getUser().isBot()) return CompletableFuture.completedFuture(Start.REFUSED);
		if (journeys.isRunning(id)) return CompletableFuture.completedFuture(Start.RUNNING);
		if (verified.isVerified(id)) {
			log.info("[Onboarding] {} ({}) is verified already", member.getUser().getName(), id);
			return CompletableFuture.completedFuture(Start.VERIFIED);
		}

		return journeys.start(id, initiator, Set.of()).thenApply(started -> {
			if (!started) return Start.REFUSED;

			if (initiator == null) log.info("[Onboarding] Started for {} ({})", member.getUser().getName(), id);
			else log.info("[Onboarding] Started for {} ({}) by {}", member.getUser().getName(), id, initiator);
			audit.post(OnboardingAudit.Entry.STARTED, id, initiator);
			return Start.STARTED;
		});
	}

	private void kick(long member) {
		Guild guild = home.guild();
		if (guild == null) return;

		String reason = texts.resolve(MESSAGES.deadline().kick(), member);
		guild.kick(UserSnowflake.fromId(member)).reason(reason).queue(
				done -> log.info("[Onboarding] Kicked {}: {}", member, reason),
				error -> log.warn("[Onboarding] Could not kick {}: {}", member, error.getMessage())
		);
	}
}
