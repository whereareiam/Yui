package me.whereareiam.yui.tickets.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.message.CommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedCommandMessages;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The first page of opening a ticket: its topic, from a menu with the suggested one chosen.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class TopicPage implements DialogPage<TicketDraft> {
	private static final CommandMessages.Topic MESSAGES = new GeneratedCommandMessages().ticket().topic();
	private static final int OPTIONS = 25;

	private final @NotNull ObjectProvider<Topics> topics;
	private final @NotNull TicketTopics names;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull MessageEmbed show(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		String description = draft.getTopic() == null
				? texts.resolve(MESSAGES.description(), user)
				: texts.resolve(MESSAGES.suggested(names.name(draft.getTopic(), user)), user);

		return embeds.primary().setTitle(texts.resolve(MESSAGES.title(), user)).setDescription(description).build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		return topics.getObject().all().keySet().stream()
				.limit(OPTIONS)
				.map(topic -> option(topic, draft, user))
				.toList();
	}

	@Override
	public void chosen(@NotNull TicketDraft draft, @NotNull List<String> values) {
		String value = values.getFirst();
		if (topics.getObject().get(value).isPresent()) draft.setTopic(value);
	}

	@Override
	public boolean complete(@NotNull TicketDraft draft) {
		return draft.getTopic() != null;
	}

	private SelectOption option(String topic, TicketDraft draft, Fluctlight user) {
		SelectOption option = SelectOption.of(names.name(topic, user), topic).withDefault(topic.equals(draft.getTopic()));
		String description = names.description(topic, user);

		return description == null ? option : option.withDescription(shorten(description));
	}

	private static String shorten(String text) {
		int most = SelectOption.DESCRIPTION_MAX_LENGTH;

		return text.length() <= most ? text : text.substring(0, most - 1) + "…";
	}
}
