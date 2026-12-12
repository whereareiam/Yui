package me.whereareiam.yui.common.conversation.closing;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.deadline.Prompt;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.common.conversation.OpenConversation;
import me.whereareiam.yui.common.message.ConversationMessages;
import me.whereareiam.yui.common.message.GeneratedConversationMessages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * What a conversation reads before it closes on its own, as the {@link Prompt}s its closing asks: the reminders of
 * {@code close.remind}, and the warning {@code warn} before it closes, with Keep open. Each is in the language of the
 * first person it is for.
 */
@Component
@RequiredArgsConstructor
public class ConversationWarning {
	private static final ConversationMessages.Close MESSAGES = new GeneratedConversationMessages().close();

	private final @NotNull TextService texts;

	/**
	 * The prompt of its idle time, counted from the last message or click: its reminders, then its warning; without
	 * {@code idle}, only its reminders.
	 *
	 * @param conversation the conversation
	 * @param since        the last message or click
	 * @return the prompt, or null when it neither closes when idle nor reminds
	 */
	@Nullable Prompt idle(@NotNull OpenConversation conversation, @NotNull Instant since) {
		Conversations.Close close = conversation.getSetup().getClose();
		List<Instant> reminders = close.getRemind().stream().map(after -> since.plusSeconds(after.getSeconds())).sorted().toList();
		Duration idle = close.getIdle();
		if (idle == null && reminders.isEmpty()) return null;

		Instant due = idle == null ? reminders.getLast() : since.plusSeconds(idle.getSeconds());
		Prompt.PromptBuilder prompt = prompt(conversation, ConversationClosing.IDLE, due, idle == null ? null : close.getWarn());
		long reader = reader(conversation);
		reminders.stream()
				.filter(at -> at.isBefore(due) || idle == null)
				.forEach(at -> prompt.reminder(reminder(at, reader, idle == null ? null : due)));

		return prompt.defaultAction(idle == null ? null : ConversationClosing.IDLE).build();
	}

	/**
	 * The prompt of its lifetime: its warning before it was open {@code after} long.
	 *
	 * @param conversation the conversation, whose close has {@code after}
	 * @param after        how long it stays open
	 * @return the prompt
	 */
	@NotNull Prompt lifetime(@NotNull OpenConversation conversation, @NotNull Duration after) {
		Instant due = conversation.getOpenedAt().plusSeconds(after.getSeconds());

		return prompt(conversation, ConversationClosing.OPEN_TOO_LONG, due, conversation.getSetup().getClose().getWarn())
				.defaultAction(ConversationClosing.OPEN_TOO_LONG)
				.build();
	}

	private Prompt.PromptBuilder prompt(OpenConversation conversation, String action, Instant due, @Nullable Duration warn) {
		long channel = conversation.getChannel().getIdLong();
		Prompt.PromptBuilder prompt = Prompt.builder()
				.key(ConversationClosing.key(action, channel))
				.channel(channel)
				.subject(Long.toString(channel))
				.dueAt(due);
		if (warn == null || warn.getSeconds() <= 0) return prompt;

		long reader = reader(conversation);
		Prompt.Answer keepOpen = new Prompt.Answer(texts.resolve(MESSAGES.keepOpen(), reader), ConversationClosing.KEEP_OPEN);

		return prompt.question(new Prompt.Question(
				texts.resolve(MESSAGES.title(), reader),
				texts.resolve(MESSAGES.description(warn.getSeconds()), reader),
				List.of(keepOpen),
				due.minusSeconds(warn.getSeconds())
		));
	}

	private Prompt.Reminder reminder(Instant at, long reader, @Nullable Instant closes) {
		String mention = "<@" + reader + ">";
		String description = closes == null
				? texts.resolve(MESSAGES.reminder().description(mention), reader)
				: texts.resolve(MESSAGES.reminder().closes(mention, "<t:" + closes.getEpochSecond() + ":R>"), reader);

		return new Prompt.Reminder(at, texts.resolve(MESSAGES.reminder().title(), reader), description);
	}

	private static long reader(OpenConversation conversation) {
		Map<Long, ConversationPart> people = conversation.getPeople();

		return people.entrySet().stream()
				.filter(person -> person.getValue().isCounted())
				.map(Map.Entry::getKey)
				.findFirst()
				.orElseGet(() -> people.keySet().iterator().next());
	}
}
