package me.whereareiam.yui.common.conversation.closing;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.config.ClosingTexts;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.common.conversation.held.OpenConversation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What a conversation reads before it closes on its own, as the {@link Prompt}s its closing asks: the reminders of
 * {@code close.remind}, and the warning {@code warn} before it closes, with Keep open for the people in it. Their
 * texts are those its purpose brought ({@code ConversationOptions.Texts.closing}), else Yui's own, each in the
 * language of the first person it is for.
 */
@Component
@RequiredArgsConstructor
public class ConversationWarning {
	private final @NotNull DefaultClosingTexts defaults;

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
		ClosingTexts own = own(conversation);
		Instant closes = idle == null ? null : due;

		List<Instant> posted = reminders.stream().filter(at -> at.isBefore(due) || idle == null).toList();
		for (Instant at : posted) {
			boolean last = at.equals(posted.getLast());
			ClosingTexts.Text text = Objects.requireNonNullElseGet(own.reminder(reader, closes, last),
					() -> defaults.reminder(reader, closes, last));
			prompt.reminder(new Prompt.Reminder(at, text.getTitle(), text.getDescription()));
		}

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
		ClosingTexts own = own(conversation);
		ClosingTexts.Text warning = Objects.requireNonNullElseGet(own.warning(reader, warn.getSeconds()),
				() -> defaults.warning(reader, warn.getSeconds()));
		String label = Objects.requireNonNullElseGet(own.keepOpen(reader), () -> defaults.keepOpen(reader));
		Prompt.Answer keepOpen = Prompt.Answer.button(label, ConversationClosing.KEEP_OPEN);

		return prompt.question(new Prompt.Question(warning.getTitle(), warning.getDescription(), List.of(keepOpen),
				Answerers.check(ConversationClosing.MEMBERS), due.minusSeconds(warn.getSeconds())));
	}

	// The texts its purpose brought; each it leaves out is Yui's own.
	private ClosingTexts own(OpenConversation conversation) {
		return Objects.requireNonNullElse(conversation.getSetup().getTexts().getClosing(), defaults);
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
