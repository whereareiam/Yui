package me.whereareiam.yui.tickets.solved;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Tells helpers when an opener answers them: once an opener writes after helpers did, Yui mentions the claimer, or
 * without one every helper who wrote since the opener last did, unless the opener's message already replied to or
 * mentioned them. An opener writing also calls off a Solved? question.
 */
@Component
@RequiredArgsConstructor
public class AnswerPings extends ListenerAdapter {
	private static final TicketMessages.Notes MESSAGES = new GeneratedTicketMessages().notes();

	private final Map<Long, Set<Long>> waiting = new ConcurrentHashMap<>();
	private final @NotNull ConversationService conversations;
	private final @NotNull TicketRepository repository;
	private final @NotNull SolvedQuestion question;
	private final @NotNull TextService texts;

	@Override
	public void onMessageReceived(@NotNull MessageReceivedEvent event) {
		long channel = event.getChannel().getIdLong();
		if (event.getAuthor().isBot() || conversations.findByChannel(channel).isEmpty()) return;

		TicketEntity ticket = repository.findByChannelId(channel).filter(TicketEntity::isOpen).orElse(null);
		if (ticket == null) return;

		long author = event.getAuthor().getIdLong();
		if (!ticket.getOpeners().contains(author)) {
			waiting.computeIfAbsent(channel, ignored -> ConcurrentHashMap.newKeySet()).add(author);
			return;
		}

		question.forget(channel);
		Set<Long> helpers = waiting.remove(channel);
		Set<Long> wrote = helpers == null ? Set.of() : helpers;
		Set<Long> told = new LinkedHashSet<>(ticket.getClaimerId() != null ? Set.of(ticket.getClaimerId()) : wrote);
		told.removeAll(addressed(event.getMessage()));
		if (told.isEmpty()) return;

		String mentions = told.stream().map(helper -> "<@" + helper + ">").collect(Collectors.joining(" "));
		event.getChannel().sendMessage(texts.resolve(MESSAGES.answered(mentions, "<@" + author + ">")))
				.setAllowedMentions(EnumSet.of(Message.MentionType.USER))
				.mention(told.stream().map(User::fromId).toList())
				.queue();
	}

	// Whom the message already reaches: those it mentions, and the author of the message it replies to.
	private static Set<Long> addressed(Message message) {
		Set<Long> addressed = message.getMentions().getUsers().stream().map(User::getIdLong).collect(Collectors.toSet());
		Message replied = message.getReferencedMessage();
		if (replied != null) addressed.add(replied.getAuthor().getIdLong());

		return addressed;
	}
}
