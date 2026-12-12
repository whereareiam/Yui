package me.whereareiam.yui.common.dialog;

import lombok.Getter;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.model.Fluctlight;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * One open dialog: whose it is, its answers and the page it stands on, where the page after the last is the preview.
 *
 * @param <S> the dialog's state
 */
@Getter
final class RunningDialog<S> {
	private final @NotNull String id;
	private final @NotNull Dialog<S> dialog;
	private final @NotNull Fluctlight user;
	private final @NotNull S state;
	private final @NotNull List<DialogPage<S>> pages;
	private int page;
	private @NotNull Instant touchedAt;

	RunningDialog(@NotNull String id, @NotNull Dialog<S> dialog, @NotNull Fluctlight user, @NotNull Instant now) {
		this.id = id;
		this.dialog = dialog;
		this.user = user;
		this.state = dialog.start();
		this.pages = List.copyOf(dialog.pages());
		this.touchedAt = now;
	}

	/**
	 * @return the page it stands on, or empty on the preview
	 */
	@NotNull Optional<DialogPage<S>> current() {
		return page < pages.size() ? Optional.of(pages.get(page)) : Optional.empty();
	}

	boolean first() {
		return page == 0;
	}

	/**
	 * @return whether the current page lets the user go on; the preview has nothing to go on to
	 */
	boolean complete() {
		return current().map(current -> current.complete(state)).orElse(false);
	}

	void back() {
		if (page > 0) page--;
	}

	void next() {
		if (complete()) page++;
	}

	void touch(@NotNull Instant now) {
		touchedAt = now;
	}
}
