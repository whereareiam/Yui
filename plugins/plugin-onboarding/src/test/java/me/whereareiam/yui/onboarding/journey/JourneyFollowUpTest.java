package me.whereareiam.yui.onboarding.journey;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.onboarding.entity.ReminderEntity;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.ReminderRepository;
import me.whereareiam.yui.onboarding.service.OnboardingTestbed;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import me.whereareiam.yui.onboarding.type.EarlierMembers;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The follow-up of a member who stops answering: a reminder after each quiet time, none twice over a restart, the
 * count starting again after an answer, and the deadline after its time, all counted from the last answer.
 */
class JourneyFollowUpTest {
	private static final long MEMBER = OnboardingTestbed.MEMBER;

	private final Reminders reminders = new Reminders();
	private final MessageChannel channel = mock(MessageChannel.class);
	private OnboardingTestbed testbed;
	private JourneyFollowUp followUp;

	@BeforeEach
	void setUp() {
		MessageCreateAction sending = mock(MessageCreateAction.class);
		when(channel.sendMessageEmbeds(any(MessageEmbed.class), any(MessageEmbed[].class))).thenReturn(sending);
		OnboardingSettings settings = new OnboardingSettings(new OnboardingSettings.Triggers(), EarlierMembers.LEAVE,
				new OnboardingSettings.FollowUp(List.of(Duration.ofDays(1), Duration.ofDays(2)),
						new OnboardingSettings.Deadline(true, Duration.ofDays(3), DeadlineAction.NOTHING)), null);
		testbed = new OnboardingTestbed(settings, channel);
		testbed.getJourneys().start(MEMBER, null).join();

		JourneyReminders reminding = new JourneyReminders(testbed.getConversations(), reminders, new KeyTextService(), new PlainEmbeds());
		followUp = new JourneyFollowUp(testbed.getJourneyService(), reminding, OnboardingTestbed.provider(settings), testbed.getService());
	}

	@Test
	void beforeTheFirstQuietTime_NothingIsSent() {
		quietFor(Duration.ofHours(23));

		followUp.check();

		verify(channel, never()).sendMessageEmbeds(any(MessageEmbed.class), any(MessageEmbed[].class));
	}

	@Test
	void afterAQuietTime_OneReminderIsSentAndNotAgainWhenCheckedOnceMore() {
		quietFor(Duration.ofHours(25));

		followUp.check();
		followUp.check();

		verify(channel, times(1)).sendMessageEmbeds(any(MessageEmbed.class), any(MessageEmbed[].class));
		assertEquals(1, reminders.findById(MEMBER).orElseThrow().getSent());
	}

	@Test
	void anAnswer_StartsTheCountAgain() {
		quietFor(Duration.ofHours(25));
		followUp.check();

		quietFor(Duration.ofHours(26));
		followUp.check();

		verify(channel, times(2)).sendMessageEmbeds(any(MessageEmbed.class), any(MessageEmbed[].class));
		assertEquals(1, reminders.findById(MEMBER).orElseThrow().getSent());
	}

	@Test
	void afterTheDeadline_TheOnboardingEndsAndIsPostedAsTimedOut() {
		quietFor(Duration.ofHours(25));
		followUp.check();

		quietFor(Duration.ofHours(73));
		followUp.check();

		assertFalse(testbed.getJourneys().isRunning(MEMBER));
		assertTrue(testbed.getAudit().recorded().contains("onboarding.timeout onboarding.audit.timeout.description <@42> none"));
		assertEquals(Optional.empty(), reminders.findById(MEMBER));
	}

	// The member last answered this long ago; a later call is a later answer.
	private void quietFor(Duration quiet) {
		Instant answered = Instant.now().minusSeconds(quiet.getSeconds());
		JourneyPosition position = new JourneyPosition(OnboardingJourneys.ID, MEMBER, "languages", answered.minusSeconds(60), answered);
		testbed.getJourneyService().place(position);
	}

	private static final class Reminders extends InMemoryRepository<ReminderEntity, Long> implements ReminderRepository {
		private Reminders() {
			super(ReminderEntity::getUserId);
		}
	}
}
