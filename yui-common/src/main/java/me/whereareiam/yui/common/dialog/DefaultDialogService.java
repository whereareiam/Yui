package me.whereareiam.yui.common.dialog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.dialog.Confirmation;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogHandle;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.dialog.HostedDialog;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.common.dialog.session.DialogKind;
import me.whereareiam.yui.common.dialog.session.DialogSessions;
import me.whereareiam.yui.common.dialog.session.RunningDialog;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Yui's {@link DialogService}: a dialog opens in a reply only its user sees, a hosted dialog where its owner places it,
 * and {@link DialogControls} and {@link DialogForms} take it from there. A confirmation is a dialog without pages,
 * whose preview is its question.
 */
@Slf4j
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
		RunningDialog<S> running = sessions.open(new DialogKind.Confirmed<>(dialog), user);

		interaction.reply(view.render(running)).setEphemeral(true).queue();
	}

	@Override
	public <S> @NotNull DialogHandle host(
			@NotNull Function<MessageEditData, CompletableFuture<?>> place,
			@NotNull Fluctlight user,
			@NotNull HostedDialog<S> dialog
	) {
		RunningDialog<S> running = sessions.open(new DialogKind.Hosted<>(dialog), user);
		if (running.current().isEmpty()) {
			sessions.end(running, "has no page that applies");
			throw new IllegalArgumentException("A hosted dialog needs a page that applies: " + running.name());
		}

		place.apply(MessageEditData.fromCreateData(view.render(running))).whenComplete((placed, failure) -> {
			if (failure == null) return;

			log.warn("[Dialogs] {} of {} could not be placed: {}", running.name(), user.getId(), failure.getMessage());
			sessions.end(running, "could not be placed");
		});

		return () -> sessions.end(running, "was ended by its owner");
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
