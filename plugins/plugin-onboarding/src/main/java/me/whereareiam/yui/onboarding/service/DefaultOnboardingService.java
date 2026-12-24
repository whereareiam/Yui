package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import me.whereareiam.yui.onboarding.journey.OfferedSteps;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.step.ListedSteps;
import me.whereareiam.yui.onboarding.journey.step.WelcomeStep;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongPredicate;

/**
 * Starts onboarding: a verified or onboarding member is left alone, anyone else gets a
 * conversation and the journey. Every member it starts for is recorded as asked. A verified member can be asked some steps
 * again, and a step once of every earlier member.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultOnboardingService implements OnboardingService {
	private final VerifiedMembers verified;
	private final OnboardingJourneys journeys;
	private final OnboardingAudit audit;
	private final AskedSteps steps;
	private final ListedSteps listed;
	private final OfferedSteps offered;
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
	public void offer(@NotNull String step, @NotNull LongPredicate open) {
		offered.offer(step, open);
	}

	@Override
	public <T> @NotNull Optional<T> settings(@NotNull String step, @NotNull Class<T> type) {
		return listed.settings(step, type);
	}

	@Override
	public @NotNull String notNow(long member) {
		return texts.resolve(new GeneratedJourneyMessages().notNow(), member);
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
}
