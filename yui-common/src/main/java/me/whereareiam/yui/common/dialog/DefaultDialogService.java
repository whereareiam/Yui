package me.whereareiam.yui.common.dialog;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Yui's {@link DialogService}: a dialog opens in a reply only its user sees, and {@link DialogControls} and
 * {@link DialogForms} take it from there.
 */
@Component
@RequiredArgsConstructor
public class DefaultDialogService implements DialogService {
	private final @NotNull DialogSessions sessions;
	private final @NotNull DialogView view;

	@Override
	public <S> void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Dialog<S> dialog) {
		RunningDialog<S> running = sessions.open(dialog, user);

		interaction.reply(view.render(running)).setEphemeral(true).queue();
	}
}
