package me.whereareiam.yui.tickets.solved;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.deadline.prompt.Prompts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.model.TicketSettings;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;

/**
 * Asks a ticket's openers whether it is solved, as a prompt only they may answer: Yes, close closes it, No, still open
 * keeps it open, and nobody answering closes it after {@code close.solved}. An opener writing in the ticket instead
 * calls the question off.
 */
@Component
@RequiredArgsConstructor
public class SolvedQuestion {
	static final String YES = "solved-yes";
	static final String NO = "solved-no";
	static final String UNANSWERED = "solved-unanswered";

	private static final TicketMessages.Solved MESSAGES = new GeneratedTicketMessages().solved();

	private final @NotNull Prompts prompts;
	private final @NotNull ObjectProvider<TicketSettings> settings;
	private final @NotNull TextService texts;
	private final @NotNull Clock clock;

	/**
	 * @param ticket the ticket
	 * @param helper who asks
	 */
	public void ask(@NotNull TicketEntity ticket, long helper) {
		long thread = ticket.getChannelId();
		List<Prompt.Answer> answers = List.of(Prompt.Answer.button(texts.resolve(MESSAGES.yes()), YES),
				Prompt.Answer.button(texts.resolve(MESSAGES.no()), NO));
		Prompt.Question question = new Prompt.Question(texts.resolve(MESSAGES.title()),
				texts.resolve(MESSAGES.description("<@" + helper + ">")), answers, Answerers.members(ticket.getOpeners()), null);

		prompts.ask(Prompt.builder()
				.key(key(thread))
				.channel(thread)
				.subject(Long.toString(thread))
				.dueAt(clock.instant().plusSeconds(settings.getObject().getClose().getSolved().getSeconds()))
				.defaultAction(UNANSWERED)
				.question(question)
				.build());
	}

	/**
	 * Calls off the question of the ticket in the thread, if one is asked.
	 *
	 * @param thread the ticket's thread, by id
	 */
	public void forget(long thread) {
		if (prompts.isAsked(key(thread))) prompts.cancel(key(thread));
	}

	private static String key(long thread) {
		return "solved." + thread;
	}
}
