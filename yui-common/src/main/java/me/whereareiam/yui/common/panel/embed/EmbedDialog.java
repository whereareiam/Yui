package me.whereareiam.yui.common.panel.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The dialog of {@code /embed}: the text, then the look, then the preview of the embed as it will look.
 */
@RequiredArgsConstructor
final class EmbedDialog implements Dialog<EmbedDraft> {
	private final @NotNull EmbedDraft draft;
	private final @NotNull List<DialogPage<EmbedDraft>> pages;
	private final @NotNull EmbedPosting posting;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull EmbedDraft start() {
		return draft;
	}

	@Override
	public @NotNull List<DialogPage<EmbedDraft>> pages() {
		return pages;
	}

	@Override
	public @NotNull MessageEmbed preview(@NotNull EmbedDraft state, @NotNull Fluctlight user) {
		return state.embed(embeds);
	}

	@Override
	public @NotNull String confirmLabel(@NotNull EmbedDraft state, @NotNull Fluctlight user) {
		return posting.label(state, user);
	}

	@Override
	public @NotNull CompletableFuture<String> confirm(@NotNull EmbedDraft state, @NotNull Fluctlight user) {
		return posting.confirm(state, user);
	}
}
