package me.whereareiam.yui.tickets.ticket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.config.ClosingTexts;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.conversation.config.ThreadOptions;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.model.TicketSettings;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Tickets as Yui's conversations of the purpose {@code tickets}: a private thread whose openers are counted and get the
 * transcript, closing as {@code settings.yml} says, and whose helpers Authority keeps in step with the topic's access.
 * After a restart the open tickets are taken up again as the plugin starts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TicketConversations {
	private static final TicketMessages.Close CLOSE = new GeneratedTicketMessages().close();

	/**
	 * The purpose of every ticket's conversation.
	 */
	public static final String PURPOSE = "tickets";

	/**
	 * Someone the ticket is for: limits count them, and they get the transcript.
	 */
	public static final ConversationPart OPENER = ConversationPart.builder("opener").counted(true).transcript(true).build();

	/**
	 * Someone added to help by hand; helpers the topic's access lets in are added by Authority.
	 */
	public static final ConversationPart HELPER = ConversationPart.builder("helper").build();

	private final @NotNull ConversationService conversations;
	private final @NotNull ChannelAccess access;
	private final @NotNull TicketRepository tickets;
	private final @NotNull ObjectProvider<Topics> topics;
	private final @NotNull ObjectProvider<TicketSettings> settings;
	private final @NotNull TicketPanel panel;
	private final @NotNull TextService texts;
	private final @NotNull Clock clock;

	/**
	 * @param parent where the thread opens
	 * @param name   the thread's name
	 * @return the options of a ticket's conversation
	 */
	public @NotNull ConversationOptions options(@Nullable ChannelRef parent, @Nullable String name) {
		TicketSettings file = settings.getObject();
		Conversations.Close close = new Conversations.Close();
		close.setIdle(file.getClose().getIdle());
		close.setWarn(file.getClose().getWarn());

		Conversations.Limit limit = new Conversations.Limit();
		limit.setOpen(file.getLimit().getOpen());
		limit.setCooldown(file.getLimit().getCooldown());

		Conversations.Transcript transcript = new Conversations.Transcript();
		transcript.setAudit(true);
		transcript.setMember(true);

		return ConversationOptions.builder()
				.via(List.of(ConversationType.THREAD))
				.thread(ThreadOptions.builder().parent(parent).build())
				.mention(true)
				.staff(List.of())
				.close(close)
				.limit(limit)
				.transcript(transcript)
				.texts(new ConversationOptions.Texts(name, null, closing()))
				.build();
	}

	// The warning before a ticket closes on its own, saying when, as a time Discord shows in the reader's own words.
	private ClosingTexts closing() {
		return new ClosingTexts() {
			@Override
			public ClosingTexts.Text warning(long reader, long seconds) {
				long closes = clock.instant().plusSeconds(seconds).getEpochSecond();

				return new ClosingTexts.Text(texts.resolve(CLOSE.warningTitle(), reader),
						texts.resolve(CLOSE.warning("<t:" + closes + ":R>"), reader));
			}
		};
	}

	/**
	 * Opens a new ticket's conversation.
	 *
	 * @param people its openers
	 * @param parent where its thread opens, or {@code null} for {@code conversations.yml}'s {@code defaults.thread.parent}
	 * @param name   its thread's name
	 * @return the conversation, or failed as {@link ConversationService#open} fails
	 */
	public @NotNull CompletableFuture<Conversation> open(@NotNull Map<Long, ConversationPart> people, @Nullable ChannelRef parent,
														 @NotNull String name) {
		return conversations.open(PURPOSE, people, options(parent, name));
	}

	/**
	 * @param ticket a ticket
	 * @return its openers, as the people its conversation opens or reopens with
	 */
	public @NotNull Map<Long, ConversationPart> openers(@NotNull TicketEntity ticket) {
		Map<Long, ConversationPart> people = new LinkedHashMap<>();
		ticket.getOpeners().forEach(opener -> people.put(opener, OPENER));

		return people;
	}

	/**
	 * Keeps the ticket's thread open to its topic's helpers, as Authority keeps channels.
	 *
	 * @param ticket a ticket
	 */
	public void keepAccess(@NotNull TicketEntity ticket) {
		topics.getObject().get(ticket.getTopic()).ifPresent(topic -> access.keep(ticket.getChannelId(),
				"tickets.topics." + ticket.getTopic() + ".access", topic.getAccess(), AccessChange.CHOSEN));
	}

	/**
	 * Stops keeping the ticket's thread in step with its topic's helpers; who is in it stays.
	 *
	 * @param ticket a ticket
	 */
	public void release(@NotNull TicketEntity ticket) {
		access.release(ticket.getChannelId());
	}

	/**
	 * @param ticket a ticket
	 * @return its open conversation
	 */
	public @NotNull Optional<Conversation> of(@NotNull TicketEntity ticket) {
		return conversations.findByChannel(ticket.getChannelId());
	}

	/**
	 * Takes up the tickets that were open when Yui stopped, keeps their threads open to their helpers again, and keeps
	 * every ticket's panel, so that Manage answers under a closed ticket too.
	 *
	 * @return completes once they are taken up
	 */
	public @NotNull CompletableFuture<Void> resume() {
		tickets.findAll().forEach(panel::keep);

		return conversations.resume(PURPOSE, stored -> options(null, null)).thenAccept(taken -> {
			taken.forEach(conversation -> tickets.findByChannelId(conversation.getChannel().getIdLong()).ifPresent(this::keepAccess));
			if (!taken.isEmpty()) log.info("[Tickets] Took up {} open tickets", taken.size());
		});
	}
}
