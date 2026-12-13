package me.whereareiam.yui.api.dialog;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * A {@link DialogService} without Discord, for the tests of Yui's plugins: notes each dialog opened, hosted and
 * confirmation asked, in its order, for the test to answer its pages itself, and draws nothing.
 */
public final class RecordingDialogService implements DialogService {
	private final List<Dialog<?>> opened = new ArrayList<>();
	private final List<Hosted> hosted = new ArrayList<>();
	private final List<Confirmation> confirmations = new ArrayList<>();

	@Override
	public <S> void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Dialog<S> dialog) {
		opened.add(dialog);
	}

	@Override
	public void confirm(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Confirmation confirmation) {
		confirmations.add(confirmation);
	}

	@Override
	public <S> @NotNull DialogHandle host(
			@NotNull Function<MessageEditData, CompletableFuture<?>> place,
			@NotNull Fluctlight user,
			@NotNull HostedDialog<S> dialog
	) {
		Hosted hosting = new Hosted(user, dialog);
		hosted.add(hosting);

		return hosting;
	}

	/**
	 * @return the dialogs opened so far, in their order
	 */
	public @NotNull List<Dialog<?>> opened() {
		return List.copyOf(opened);
	}

	/**
	 * @return the hosted dialogs so far, in their order
	 */
	public @NotNull List<Hosted> hosted() {
		return List.copyOf(hosted);
	}

	/**
	 * @return the confirmations asked so far, in their order
	 */
	public @NotNull List<Confirmation> confirmations() {
		return List.copyOf(confirmations);
	}

	/**
	 * One hosted dialog: whom it asks, the dialog, and whether its owner ended it.
	 */
	public static final class Hosted implements DialogHandle {
		private final @NotNull Fluctlight user;
		private final @NotNull HostedDialog<?> dialog;
		private boolean ended;

		private Hosted(@NotNull Fluctlight user, @NotNull HostedDialog<?> dialog) {
			this.user = user;
			this.dialog = dialog;
		}

		@Override
		public void end() {
			ended = true;
		}

		public @NotNull Fluctlight user() {
			return user;
		}

		/**
		 * @param state the type of the dialog's state, which the test knows
		 * @return the dialog
		 */
		@SuppressWarnings("unchecked")
		public <S> @NotNull HostedDialog<S> dialog(@NotNull Class<S> state) {
			return (HostedDialog<S>) dialog;
		}

		public boolean ended() {
			return ended;
		}
	}
}
