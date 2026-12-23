package me.whereareiam.yui.tickets.ticket;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.ChosenEmbed;
import me.whereareiam.yui.api.message.embed.EmbedChoice;
import me.whereareiam.yui.api.message.embed.EmbedChoices;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.model.TicketSettings;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What a ticket's thread shows, in the server's language, each drawn with the embed {@code settings.yml} chooses for it
 * under {@code embeds}. A panel's embed may insert {@code {number}}, {@code {topic}}, {@code {description}},
 * {@code {openers}} and {@code {claimer}}, a closed one's also {@code {reason}}; that of the closing message
 * {@code {number}}, {@code {member}} and {@code {reason}}.
 */
@Component
@RequiredArgsConstructor
public class TicketEmbeds implements EmbedChoices {
	private static final TicketMessages MESSAGES = new GeneratedTicketMessages();
	private static final Set<String> OPEN = Set.of("number", "topic", "description", "openers", "claimer");
	private static final Set<String> CLOSING = Set.of("number", "member", "reason");

	private final @NotNull ObjectProvider<TicketSettings> settings;
	private final @NotNull TicketTopics topics;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull List<EmbedChoice> choices() {
		TicketSettings.MessageEmbeds chosen = settings.getObject().getEmbeds();
		Set<String> closed = new HashSet<>(OPEN);
		closed.add("reason");

		return List.of(
				new EmbedChoice("settings.yml: embeds.open", chosen.getOpen(), OPEN),
				new EmbedChoice("settings.yml: embeds.closed", chosen.getClosed(), closed),
				new EmbedChoice("settings.yml: embeds.closing", chosen.getClosing(), CLOSING)
		);
	}

	/**
	 * @param ticket a ticket
	 * @return its panel, as the ticket stands
	 */
	public @NotNull MessageEmbed panel(@NotNull TicketEntity ticket) {
		String topic = topics.name(ticket.getTopic(), null);
		String claimer = ticket.getClaimerId() == null ? texts.resolve(MESSAGES.opened().unclaimed()) : mention(ticket.getClaimerId());
		String openers = ticket.getOpeners().stream().map(TicketEmbeds::mention).collect(Collectors.joining(", "));
		EmbedBuilder own = new EmbedBuilder()
				.setTitle(texts.resolve(MESSAGES.opened().title(ticket.getNumber(), topic)))
				.setDescription(ticket.getDescription())
				.addField(texts.resolve(MESSAGES.opened().openers()), openers, true)
				.addField(texts.resolve(MESSAGES.opened().claimer()), claimer, true);

		TicketSettings.MessageEmbeds chosen = settings.getObject().getEmbeds();
		ChosenEmbed.ChosenEmbedBuilder panel = ChosenEmbed.builder()
				.embed(ticket.isOpen() ? chosen.getOpen() : chosen.getClosed())
				.value("number", Value.number(ticket.getNumber()))
				.value("topic", Value.text(topic))
				.value("description", Value.text(Objects.requireNonNullElse(ticket.getDescription(), "")))
				.value("openers", Value.text(openers))
				.value("claimer", Value.text(claimer));

		if (!ticket.isOpen()) {
			String reason = String.valueOf(ticket.getClosure().getReason());
			own.addField(texts.resolve(MESSAGES.opened().closed()), reason, false);
			panel.value("reason", Value.text(reason));
		}

		return embeds.of(panel.own(own.build()).build()).build();
	}

	/**
	 * @return what stands in place of the panel of a ticket Yui no longer keeps
	 */
	public @NotNull MessageEmbed gone() {
		return embeds.secondary().setDescription(texts.resolve(MESSAGES.opened().gone())).build();
	}

	/**
	 * @param ticket the ticket
	 * @param member who closed it
	 * @param reason why
	 * @return the message that says so
	 */
	public @NotNull MessageEmbed closing(@NotNull TicketEntity ticket, long member, @NotNull String reason) {
		MessageEmbed own = new EmbedBuilder()
				.setTitle(texts.resolve(MESSAGES.close().closed()))
				.setDescription(texts.resolve(MESSAGES.close().description(mention(member), reason)))
				.build();

		return embeds.of(ChosenEmbed.builder()
				.embed(settings.getObject().getEmbeds().getClosing())
				.value("number", Value.number(ticket.getNumber()))
				.value("member", Value.text(mention(member)))
				.value("reason", Value.text(reason))
				.own(own)
				.build()).build();
	}

	private static String mention(long member) {
		return "<@" + member + ">";
	}
}
