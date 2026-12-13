package me.whereareiam.yui.common.dialog.session;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.HostedDialog;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * How an open dialog takes its answers: kept until the user confirms them on a preview, or saved as they are given.
 *
 * @param <S> the dialog's state
 */
public sealed interface DialogKind<S> {
	@NotNull S start();

	@NotNull List<DialogPage<S>> pages();

	/**
	 * @return the name of the dialog its owner wrote, for the log
	 */
	@NotNull String name();

	/**
	 * A {@link Dialog}: in a reply only its user sees, which Discord keeps editable for a while, with a preview after
	 * the last page and Cancel under every page.
	 *
	 * @param <S> the dialog's state
	 */
	@Getter
	@RequiredArgsConstructor
	final class Confirmed<S> implements DialogKind<S> {
		private final @NotNull Dialog<S> dialog;

		@Override
		public @NotNull S start() {
			return dialog.start();
		}

		@Override
		public @NotNull List<DialogPage<S>> pages() {
			return dialog.pages();
		}

		@Override
		public @NotNull String name() {
			return dialog.getClass().getSimpleName();
		}
	}

	/**
	 * A {@link HostedDialog}: on a message its owner placed, each answer saved, Done on the last page.
	 *
	 * @param <S> the dialog's state
	 */
	@Getter
	@RequiredArgsConstructor
	final class Hosted<S> implements DialogKind<S> {
		private final @NotNull HostedDialog<S> dialog;

		@Override
		public @NotNull S start() {
			return dialog.start();
		}

		@Override
		public @NotNull List<DialogPage<S>> pages() {
			return dialog.pages();
		}

		@Override
		public @NotNull String name() {
			return dialog.getClass().getSimpleName();
		}
	}
}
