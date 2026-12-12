package me.whereareiam.yui.tickets.change;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.CommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedCommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedSettingsMessages;
import me.whereareiam.yui.tickets.message.SettingsMessages;
import me.whereareiam.yui.tickets.open.TicketDraft;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketPanel;
import me.whereareiam.yui.tickets.ticket.TicketPlaces;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Opens a ticket from a confirmed draft: a private thread under the topic's channel, or under the channel it was asked
 * for in, or under {@code settings.yml}'s {@code parent}; its openers in it, its topic's helpers kept in it by
 * Authority, and its first message with Manage.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TicketOpening {
	private static final CommandMessages.Problem PROBLEMS = new GeneratedCommandMessages().ticket().problem();
	private static final SettingsMessages SETTINGS = new GeneratedSettingsMessages();
	private static final int NAME = 100;
	private static final int EXCERPT = 500;

	private final @NotNull TicketConversations tickets;
	private final @NotNull TicketRepository repository;
	private final @NotNull TicketPlaces places;
	private final @NotNull TicketPanel panel;
	private final @NotNull TicketTopics topics;
	private final @NotNull TicketAudit audit;
	private final @NotNull TextService texts;
	private final @NotNull Clock clock;

	/**
	 * @param draft  the confirmed draft
	 * @param opener who opens it
	 * @return the thread's mention, or failed with the text the opener reads
	 */
	public @NotNull CompletableFuture<String> open(@NotNull TicketDraft draft, @NotNull Fluctlight opener) {
		String topic = draft.getTopic();
		if (topic == null) return refused(opener, PROBLEMS.noPlace());

		ChannelRef parent = places.parent(topic, draft.getAskedIn());

		Set<Long> openers = new LinkedHashSet<>();
		openers.add(opener.getId());
		if (Boolean.TRUE.equals(draft.getOthers())) openers.addAll(draft.getPeople());
		Map<Long, ConversationPart> people = new LinkedHashMap<>();
		openers.forEach(id -> people.put(id, TicketConversations.OPENER));

		return tickets.open(people, parent, name(topic, opener))
				.thenCompose(conversation -> opened(conversation, draft, topic, openers, opener))
				.exceptionallyCompose(failure -> refused(opener, problem(failure)));
	}

	private CompletableFuture<String> opened(Conversation conversation, TicketDraft draft, String topic, Set<Long> openers,
											 Fluctlight opener) {
		long thread = conversation.getChannel().getIdLong();
		String description = draft.getDescription() == null ? "" : draft.getDescription();
		TicketEntity ticket = repository.save(new TicketEntity(thread, topic, description, openers, clock.instant()));
		tickets.keepAccess(ticket);
		log.info("[Tickets] {} opened ticket #{} about {} in {}", opener.getId(), ticket.getId(), topic, thread);

		audit.post(TicketAudit.Entry.OPENED, ticket, opener.getId(), excerpt(description));

		panel.keep(ticket);

		return CompletableFuture.completedFuture("<#" + thread + ">");
	}

	private static String excerpt(String description) {
		return description.length() <= EXCERPT ? description : description.substring(0, EXCERPT - 1) + "…";
	}

	private String name(String topic, Fluctlight opener) {
		String name = texts.resolve(SETTINGS.threadName(topics.name(topic, null), opener.getName()));

		return name.length() <= NAME ? name : name.substring(0, NAME - 1) + "…";
	}

	private static Message problem(Throwable failure) {
		Throwable cause = failure instanceof CompletionException && failure.getCause() != null ? failure.getCause() : failure;
		if (!(cause instanceof ConversationRefusedException refused)) return PROBLEMS.failed();

		return switch (refused.getReason()) {
			case LIMIT -> PROBLEMS.limit();
			case COOLDOWN -> PROBLEMS.cooldown();
			case NO_TYPE -> PROBLEMS.failed();
		};
	}

	private CompletableFuture<String> refused(Fluctlight opener, Message problem) {
		return CompletableFuture.failedFuture(new IllegalStateException(texts.resolve(problem, opener)));
	}
}
