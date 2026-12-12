package me.whereareiam.yui.common.dialog;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.Confirmation;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Yui's {@link DialogService}: a dialog opens in a reply only its user sees, and {@link DialogControls} and
 * {@link DialogForms} take it from there. A confirmation is a dialog without pages, whose preview is its question.
 */
@Component
@RequiredArgsConstructor
public class DefaultDialogService implements DialogService {
	private static final Words WORDS = new GeneratedWords();

	private final @NotNull DialogSessions sessions;
	private final @NotNull DialogView view;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public <S> void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Dialog<S> dialog) {
		RunningDialog<S> running = sessions.open(dialog, user);

		interaction.reply(view.render(running)).setEphemeral(true).queue();
	}

	@Override
	public void confirm(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Confirmation confirmation) {
		open(interaction, user, new ConfirmationDialog(confirmation, texts, embeds));
	}

	/**
	 * A confirmation as a dialog: its state is the confirmation itself, and it has no pages.
	 */
	@RequiredArgsConstructor
	private static final class ConfirmationDialog implements Dialog<Confirmation> {
		private final @NotNull Confirmation confirmation;
		private final @NotNull TextService texts;
		private final @NotNull Embeds embeds;

		@Override
		public @NotNull Confirmation start() {
			return confirmation;
		}

		@Override
		public @NotNull List<DialogPage<Confirmation>> pages() {
			return List.of();
		}

		@Override
		public @NotNull MessageEmbed preview(@NotNull Confirmation state, @NotNull Fluctlight user) {
			return embeds.warning().setTitle(state.getTitle()).setDescription(state.getText()).build();
		}

		@Override
		public @NotNull String confirmLabel(@NotNull Confirmation state, @NotNull Fluctlight user) {
			String label = state.getConfirmLabel();

			return label == null ? texts.resolve(WORDS.confirm(), user) : label;
		}

		@Override
		public @NotNull CompletableFuture<String> confirm(@NotNull Confirmation state, @NotNull Fluctlight user) {
			return state.getOnConfirm().get();
		}
	}
}
