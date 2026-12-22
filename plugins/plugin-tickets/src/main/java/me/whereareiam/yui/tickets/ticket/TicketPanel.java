package me.whereareiam.yui.tickets.ticket;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.tickets.Tickets;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * A ticket's panel, kept as the first message of its thread through Yui's panels: the description, the openers, who
 * claimed it and whether it closed, drawn from the ticket as it is stored, in the server's language, with Manage under
 * it. And notes of what happened in the thread, such as a claim, which ping nobody.
 */
@Component
@RequiredArgsConstructor
public class TicketPanel {
	private static final TicketMessages MESSAGES = new GeneratedTicketMessages();

	private final @NotNull PanelService panels;
	private final @NotNull TicketRepository repository;
	private final @NotNull TicketTopics topics;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull HomeGuild home;

	/**
	 * Keeps the ticket's panel in its thread, posting it when it has none.
	 *
	 * @param ticket the ticket
	 */
	public void keep(@NotNull TicketEntity ticket) {
		long thread = ticket.getChannelId();
		panels.keep(Panel.builder()
				.id(id(thread))
				.channel(thread)
				.content((PanelDrawing) () -> List.of(draw(thread)))
				.control(ActionButton.builder().action(Tickets.ID + ":manage").build())
				.build());
	}

	/**
	 * Draws the ticket's panel again, as the ticket now stands.
	 *
	 * @param ticket the ticket
	 */
	public void redraw(@NotNull TicketEntity ticket) {
		panels.redraw(id(ticket.getChannelId()));
	}

	/**
	 * Writes a note in the ticket's thread.
	 *
	 * @param ticket the ticket
	 * @param note   what happened
	 */
	public void note(@NotNull TicketEntity ticket, @NotNull Message note) {
		ThreadChannel thread = home.channel(ThreadChannel.class, ticket.getChannelId());
		if (thread != null) thread.sendMessage(texts.resolve(note)).setAllowedMentions(List.of()).queue();
	}

	/**
	 * Writes in the ticket's thread who closed it and why.
	 *
	 * @param ticket the ticket
	 * @param member who closed it
	 * @param reason why
	 * @return completes once it is written, also when it could not be
	 */
	public @NotNull CompletableFuture<Void> closing(@NotNull TicketEntity ticket, long member, @NotNull String reason) {
		ThreadChannel thread = home.channel(ThreadChannel.class, ticket.getChannelId());
		if (thread == null) return CompletableFuture.completedFuture(null);

		MessageEmbed closed = embeds.secondary()
				.setTitle(texts.resolve(MESSAGES.close().closed()))
				.setDescription(texts.resolve(MESSAGES.close().description("<@" + member + ">", reason)))
				.build();

		return thread.sendMessageEmbeds(closed).setAllowedMentions(List.of()).submit()
				.<Void>thenApply(sent -> null)
				.exceptionally(failure -> null);
	}

	private MessageEmbed draw(long thread) {
		TicketEntity ticket = repository.findByChannelId(thread).orElse(null);
		if (ticket == null) return embeds.secondary().setDescription(texts.resolve(MESSAGES.opened().gone())).build();

		String claimer = ticket.getClaimerId() == null ? texts.resolve(MESSAGES.opened().unclaimed()) : "<@" + ticket.getClaimerId() + ">";
		String openers = ticket.getOpeners().stream().map(opener -> "<@" + opener + ">").collect(Collectors.joining(", "));
		MessageEmbed.Field closed = ticket.isOpen() ? null : new MessageEmbed.Field(texts.resolve(MESSAGES.opened().closed()),
				String.valueOf(ticket.getClosure().getReason()), false);

		EmbedBuilder embed = (ticket.isOpen() ? embeds.primary() : embeds.secondary())
				.setTitle(texts.resolve(MESSAGES.opened().title(ticket.getNumber(), topics.name(ticket.getTopic(), null))))
				.setDescription(ticket.getDescription())
				.addField(texts.resolve(MESSAGES.opened().openers()), openers, true)
				.addField(texts.resolve(MESSAGES.opened().claimer()), claimer, true);
		if (closed != null) embed.addField(closed);

		return embed.build();
	}

	private static String id(long thread) {
		return "ticket-" + thread;
	}
}
