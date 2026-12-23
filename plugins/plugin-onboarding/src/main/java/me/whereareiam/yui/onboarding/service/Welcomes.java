package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import net.dv8tion.jda.api.entities.Message.MentionType;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;

/**
 * Welcomes a member in public once they finished onboarding and are verified, where {@link WelcomeChannels} says.
 * Only a verification counts: a member who rejoins gets their role back without one and is not welcomed again, and a
 * member whose onboarding began as one of an earlier member is welcomed only with {@code welcome.earlier-members}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Welcomes {
	private final @NotNull ObjectProvider<OnboardingSettings> settings;
	private final @NotNull AskedSteps steps;
	private final @NotNull WelcomeChannels channels;
	private final @NotNull OnboardingEmbeds embeds;
	private final @NotNull Clock clock;

	@EventListener
	public void onVerified(@NotNull MemberVerifiedEvent event) {
		long member = event.getMember();
		if (steps.wasAskedAsEarlier(member) && !settings.getObject().getWelcome().isEarlierMembers()) return;

		channels.of(member).ifPresent(target -> target.getChannel()
				.sendMessageEmbeds(embeds.welcome(member, target.getLanguage(), clock.instant()))
				.setAllowedMentions(List.of(MentionType.USER))
				.mentionUsers(member)
				.queue(sent -> log.info("[Onboarding] Welcomed {} in {}", member, target.getChannel().getIdLong()),
						error -> log.warn("[Onboarding] Could not welcome {}: {}", member, error.getMessage())));
	}
}
