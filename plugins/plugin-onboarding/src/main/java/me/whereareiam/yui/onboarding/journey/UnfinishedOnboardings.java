package me.whereareiam.yui.onboarding.journey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.message.GeneratedSettingsMessages;
import me.whereareiam.yui.onboarding.message.SettingsMessages;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.service.OnboardingAudit;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.UserSnowflake;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * What follows when an onboarding ends before the member finished it: they stopped answering, their conversation was
 * closed, or they left.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UnfinishedOnboardings {
	private static final SettingsMessages MESSAGES = new GeneratedSettingsMessages();

	private final OnboardingJourneys journeys;
	private final OnboardingAudit audit;
	private final ObjectProvider<OnboardingSettings> onboarding;
	private final TextService texts;
	private final HomeGuild home;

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
