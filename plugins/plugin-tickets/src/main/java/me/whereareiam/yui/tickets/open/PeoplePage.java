package me.whereareiam.yui.tickets.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.message.CommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedCommandMessages;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The second page of opening a ticket: whether someone else has the problem, and on yes, who, from a member menu.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class PeoplePage implements DialogPage<TicketDraft> {
	private static final CommandMessages.People MESSAGES = new GeneratedCommandMessages().ticket().people();
	private static final String YES = "yes";
	private static final String NO = "no";
	private static final int PEOPLE = 5;

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull MessageEmbed show(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		String description = texts.resolve(Boolean.TRUE.equals(draft.getOthers()) ? MESSAGES.whom() : MESSAGES.description(), user);
		if (!draft.getPeople().isEmpty())
			description += "\n" + draft.getPeople().stream().map(person -> "<@" + person + ">").collect(Collectors.joining(", "));

		return embeds.primary().setTitle(texts.resolve(MESSAGES.title(), user)).setDescription(description).build();
	}

	@Override
	public @NotNull List<SelectOption> choices(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		return List.of(
				SelectOption.of(texts.resolve(MESSAGES.no(), user), NO).withDefault(Boolean.FALSE.equals(draft.getOthers())),
				SelectOption.of(texts.resolve(MESSAGES.yes(), user), YES).withDefault(Boolean.TRUE.equals(draft.getOthers()))
		);
	}

	@Override
	public void chosen(@NotNull TicketDraft draft, @NotNull List<String> values) {
		draft.setOthers(YES.equals(values.getFirst()));
	}

	@Override
	public int people(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		return Boolean.TRUE.equals(draft.getOthers()) ? PEOPLE : 0;
	}

	@Override
	public void picked(@NotNull TicketDraft draft, @NotNull List<Long> people) {
		draft.setPeople(people.stream().distinct().toList());
	}

	@Override
	public boolean complete(@NotNull TicketDraft draft) {
		return Boolean.FALSE.equals(draft.getOthers()) || Boolean.TRUE.equals(draft.getOthers()) && !draft.getPeople().isEmpty();
	}
}
