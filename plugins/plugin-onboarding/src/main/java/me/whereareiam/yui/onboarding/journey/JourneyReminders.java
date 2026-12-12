package me.whereareiam.yui.onboarding.journey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.onboarding.entity.ReminderEntity;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import me.whereareiam.yui.onboarding.repository.ReminderRepository;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * The reminders of {@code follow-up.reminders}: posted in the member's conversation after each quiet time, counted
 * from their last answer, and kept in {@code onboarding_reminders}, so that none is sent twice, over a restart either.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JourneyReminders {
	private static final JourneyMessages.Reminder MESSAGES = new GeneratedJourneyMessages().reminder();

	private final ConversationService conversations;
	private final ReminderRepository reminders;
	private final TextService texts;
	private final Embeds embeds;

	/**
	 * Posts the member's next reminder when its quiet time has passed.
	 *
	 * @param position where the member's onboarding stands
	 * @param quiet    seconds since the member's last answer
	 * @param due      the quiet times, in order
	 * @param deadline when the deadline comes, or null without one; the last reminder names it
	 */
	void remind(JourneyPosition position, long quiet, List<Duration> due, Instant deadline) {
		long member = position.getParticipantId();
		int sent = reminders.findById(member)
				.filter(reminder -> reminder.getAnsweredAt().equals(position.getAnsweredAt()))
				.map(ReminderEntity::getSent)
				.orElse(0);
		if (sent >= due.size() || quiet < due.get(sent).getSeconds()) return;

		Conversation conversation = conversations.find(member, OnboardingJourneys.ID).orElse(null);
		if (conversation == null) return;

		Instant named = sent == due.size() - 1 ? deadline : null;
		log.info("[Onboarding] Reminding {} ({} of {}), quiet for {} hours", member, sent + 1, due.size(), quiet / 3600);
		conversation.getChannel().sendMessageEmbeds(reminder(member, named)).queue();
		reminders.save(new ReminderEntity(member, position.getAnsweredAt(), sent + 1));
	}

	/**
	 * Forgets the reminders the member got, once their onboarding ended.
	 */
	void forget(long member) {
		reminders.deleteById(member);
	}

	private MessageEmbed reminder(long member, Instant deadline) {
		String mention = "<@" + member + ">";
		String description = deadline == null
				? texts.resolve(MESSAGES.description(mention), member)
				: texts.resolve(MESSAGES.last(mention, "<t:" + deadline.getEpochSecond() + ":R>"), member);

		return embeds.info()
				.setTitle(texts.resolve(MESSAGES.title(), member))
				.setDescription(description)
				.build();
	}
}
