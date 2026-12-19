package me.whereareiam.yui.tickets.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogField;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.message.CommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedCommandMessages;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The last page of opening a ticket: what the openers need, through a form.
 */
@Component
@Order(3)
@RequiredArgsConstructor
public class DescriptionPage implements DialogPage<TicketDraft> {
	private static final CommandMessages.Describe MESSAGES = new GeneratedCommandMessages().ticket().describe();
	private static final String TEXT = "description";
	private static final int LENGTH = 2000;

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull MessageEmbed show(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		String description = draft.getDescription() == null ? texts.resolve(MESSAGES.description(), user) : draft.getDescription();

		return embeds.primary().setTitle(texts.resolve(MESSAGES.title(), user)).setDescription(description).build();
	}

	@Override
	public @NotNull List<DialogField> fields(@NotNull TicketDraft draft, @NotNull Fluctlight user) {
		return List.of(DialogField.builder()
				.id(TEXT)
				.label(texts.resolve(MESSAGES.field(), user))
				.paragraph(true)
				.required(true)
				.value(draft.getDescription())
				.maxLength(LENGTH)
				.build());
	}

	@Override
	public void answered(@NotNull TicketDraft draft, @NotNull Map<String, String> values) {
		draft.setDescription(values.get(TEXT));
	}

	@Override
	public boolean complete(@NotNull TicketDraft draft) {
		return draft.getDescription() != null && !draft.getDescription().isBlank();
	}
}
