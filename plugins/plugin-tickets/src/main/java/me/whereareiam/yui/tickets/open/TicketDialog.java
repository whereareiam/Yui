package me.whereareiam.yui.tickets.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The dialog of opening one ticket, from its draft: the topic, whether others share the problem, the description, then
 * the preview with Open ticket.
 */
@RequiredArgsConstructor
final class TicketDialog implements Dialog<TicketDraft> {
	private final @NotNull TicketDraft draft;
	private final @NotNull List<DialogPage<TicketDraft>> pages;
	private final @NotNull TicketPreview preview;

	@Override
	public @NotNull TicketDraft start() {
		return draft;
	}

	@Override
	public @NotNull List<DialogPage<TicketDraft>> pages() {
		return pages;
	}

	@Override
	public @NotNull MessageEmbed preview(@NotNull TicketDraft state, @NotNull Fluctlight user) {
		return preview.preview(state, user);
	}

	@Override
	public @NotNull String confirmLabel(@NotNull TicketDraft state, @NotNull Fluctlight user) {
		return preview.label(user);
	}

	@Override
	public @NotNull CompletableFuture<String> confirm(@NotNull TicketDraft state, @NotNull Fluctlight user) {
		return preview.confirm(state, user);
	}
}
