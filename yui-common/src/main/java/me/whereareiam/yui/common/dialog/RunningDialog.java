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
		this.page = following(-1);
	}

	/**
	 * @return the page it stands on, or empty on the preview
	 */
	@NotNull Optional<DialogPage<S>> current() {
		return page < pages.size() ? Optional.of(pages.get(page)) : Optional.empty();
	}

	boolean first() {
		return preceding(page) < 0;
	}

	/**
	 * @return the number of the page it stands on among the pages that apply, from one
	 */
	int number() {
		return (int) pages.subList(0, Math.min(page, pages.size())).stream().filter(this::applies).count() + 1;
	}

	/**
	 * @return how many pages apply to the answers as they are
	 */
	int count() {
		return (int) pages.stream().filter(this::applies).count();
	}

	/**
	 * @return whether the current page lets the user go on; the preview has nothing to go on to
	 */
	boolean complete() {
		return current().map(current -> current.complete(state)).orElse(false);
	}

	void back() {
		int before = preceding(page);
		if (before >= 0) page = before;
	}

	void next() {
		if (complete()) page = following(page);
	}

	// The next page after the given one that applies, or the preview.
	private int following(int from) {
		int next = from + 1;
		while (next < pages.size() && !applies(pages.get(next))) next++;

		return next;
	}

	// The last page before the given one that applies, or -1 when there is none.
	private int preceding(int from) {
		int before = from - 1;
		while (before >= 0 && !applies(pages.get(before))) before--;

		return before;
	}

	private boolean applies(DialogPage<S> candidate) {
		return candidate.applies(state);
	}

	void touch(@NotNull Instant now) {
		touchedAt = now;
	}
}
