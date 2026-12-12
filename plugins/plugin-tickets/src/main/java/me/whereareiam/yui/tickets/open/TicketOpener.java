package me.whereareiam.yui.tickets.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.message.CommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedCommandMessages;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.ticket.TopicSuggestions;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Opens the dialog of a new ticket, from {@code /ticket} or a button: with the topic the button names, or the one
 * suggested where the member asks, chosen.
 */
@Component
@RequiredArgsConstructor
public class TicketOpener {
	private static final CommandMessages.Problem PROBLEMS = new GeneratedCommandMessages().ticket().problem();

	private final @NotNull DialogService dialogs;
	private final @NotNull TopicSuggestions suggestions;
	private final @NotNull ObjectProvider<Topics> topics;
	private final @NotNull List<DialogPage<TicketDraft>> pages;
	private final @NotNull TicketPreview preview;
	private final @NotNull Replies replies;

	/**
	 * @param interaction the command or button
	 * @param member      who asks
	 * @param topic       the topic a button names, or {@code null} to suggest one
	 */
	public void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight member, @Nullable String topic) {
		if (topics.getObject().all().isEmpty()) {
			replies.warning(interaction, PROBLEMS.noTopics());
			return;
		}

		TicketDraft draft = new TicketDraft(interaction.getGuildChannel() == null ? null : interaction.getGuildChannel().getIdLong());
		CompletableFuture<Optional<String>> chosen = topic != null
				? CompletableFuture.completedFuture(Optional.of(topic))
				: suggestions.suggest(interaction);
		chosen.thenAccept(found -> {
			draft.setTopic(found.orElse(null));
			dialogs.open(interaction, member, new TicketDialog(draft, pages, preview));
		});
	}
}
