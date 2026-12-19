package me.whereareiam.yui.tickets.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.change.TicketOpening;
import me.whereareiam.yui.tickets.message.CommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedCommandMessages;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * The end of opening a ticket: the preview of the draft, the label of Open ticket, and opening it once confirmed.
 */
@Component
@RequiredArgsConstructor
public class TicketPreview {
	private static final CommandMessages.Confirm MESSAGES = new GeneratedCommandMessages().ticket().confirm();

	private final @NotNull TicketOpening opening;
	private final @NotNull TicketTopics names;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@NotNull MessageEmbed preview(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		String topic = draft.getTopic() == null ? "" : names.name(draft.getTopic(), user);
		EmbedBuilder embed = embeds.primary().setTitle(topic).setDescription(draft.getDescription());
		if (Boolean.TRUE.equals(draft.getOthers()) && !draft.getPeople().isEmpty())
			embed.addField(texts.resolve(MESSAGES.with(), user),
					draft.getPeople().stream().map(person -> "<@" + person + ">").collect(Collectors.joining(", ")), false);

		return embed.build();
	}

	@NotNull String label(@NotNull Fluctlight user) {
		return texts.resolve(MESSAGES.label(), user);
	}

	@NotNull CompletableFuture<String> confirm(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		return opening.open(draft, user).thenApply(thread -> texts.resolve(MESSAGES.opened(thread), user));
	}
}
