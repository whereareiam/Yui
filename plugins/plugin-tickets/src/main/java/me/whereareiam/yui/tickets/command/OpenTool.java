package me.whereareiam.yui.tickets.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import me.whereareiam.yui.assistant.api.model.ToolCall;
import me.whereareiam.yui.assistant.api.model.ToolParameter;
import me.whereareiam.yui.tickets.change.TicketOpening;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.open.TicketDraft;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import me.whereareiam.yui.tickets.ticket.TopicSuggestions;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.stream.Collectors;

/**
 * Assistant's tool {@code tickets:open}: opens a ticket for the member who wrote the message, and for nobody else, the
 * way the dialog of {@code /ticket} opens one once confirmed: about the topic the model names, or the one suggested where
 * the member wrote, under the place its topic and the channel decide, within {@code limit.open} and
 * {@code limit.cooldown}. The member is the message's author, never the model's.
 */
@Component
@WithPlugin("assistant")
@RequiredArgsConstructor
public class OpenTool implements AssistantTool {
	private static final int DESCRIPTION = 2000;

	private final @NotNull TicketOpening opening;
	private final @NotNull ObjectProvider<Topics> topics;
	private final @NotNull TopicSuggestions suggestions;
	private final @NotNull TicketTopics names;
	private final @NotNull FluctlightService fluctlights;

	@Override
	public @NotNull String name() {
		return "open";
	}

	@Override
	public @NotNull String description() {
		return "Opens a ticket, a private thread with the staff, for the member you are answering, when they need a human. "
				+ "Only for them, never for anyone else. First tell them you can open one and about what, and call it only "
				+ "after they said yes.";
	}

	@Override
	public @NotNull List<ToolParameter> parameters() {
		return List.of(
				ToolParameter.optionalText("topic", "The topic's id; leave it out for the topic suggested where the member wrote"),
				ToolParameter.text("description", "What the member needs, in a few sentences from the conversation, for the staff"));
	}

	@Override
	public @NotNull String run(@NotNull ToolCall call) {
		Message message = call.getContext().getMessage();
		Fluctlight opener = fluctlights.get(call.getContext().getMember().getUser());
		String description = call.getArguments().text("description").strip();
		if (description.isEmpty()) throw new ToolMistakeException("The description must not be empty.");
		if (description.length() > DESCRIPTION)
			throw new ToolMistakeException("The description must be at most " + DESCRIPTION + " characters.");

		String topic = call.getArguments().optionalText("topic").orElseGet(() -> suggestions.suggest(message).join()
				.orElseThrow(() -> new ToolMistakeException("No topic is suggested here; name one of " + topics() + ".")));
		if (topics.getObject().get(topic).isEmpty())
			throw new ToolMistakeException("There is no topic " + topic + "; the topics are " + topics() + ".");

		TicketDraft draft = new TicketDraft(message.isFromGuild() ? message.getGuildChannel().getIdLong() : null);
		draft.setTopic(topic);
		draft.setOthers(false);
		draft.setDescription(description);

		return opening.open(draft, opener)
				.handle((thread, failure) -> failure == null
						? "Opened the ticket " + thread + " for the member; tell them to go there."
						: "The ticket did not open: " + reason(failure))
				.join();
	}

	private String topics() {
		String all = topics.getObject().all().keySet().stream()
				.map(id -> id + " (" + names.name(id, null) + ")")
				.collect(Collectors.joining(", "));

		return all.isEmpty() ? "none, so no ticket opens" : all;
	}

	// The failure of opening carries what the member reads, as a dialog shows it.
	private static String reason(Throwable failure) {
		Throwable cause = failure instanceof CompletionException && failure.getCause() != null ? failure.getCause() : failure;

		return cause.getMessage();
	}
}
