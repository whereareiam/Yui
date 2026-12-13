package me.whereareiam.yui.common.dialog.session;

import lombok.Getter;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.model.Fluctlight;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * One open dialog: whose it is, its answers and the page it stands on, where the page after the last is the preview of
 * a dialog that is confirmed; a hosted dialog has none and stays on its last page, where Next is Done.
 *
 * @param <S> the dialog's state
 */
@Getter
public final class RunningDialog<S> {
	private final @NotNull String id;
	private final @NotNull DialogKind<S> kind;
	private final @NotNull Fluctlight user;
	private final @NotNull S state;
	private final @NotNull List<DialogPage<S>> pages;
	private int page;
	private @NotNull Instant touchedAt;

	public RunningDialog(@NotNull String id, @NotNull DialogKind<S> kind, @NotNull Fluctlight user, @NotNull Instant now) {
		this.id = id;
		this.kind = kind;
		this.user = user;
		this.state = kind.start();
		this.pages = List.copyOf(kind.pages());

		this.touchedAt = now;
		this.page = following(-1);
	}

	/**
	 * @return the page it stands on, or empty on the preview
	 */
	public @NotNull Optional<DialogPage<S>> current() {
		return page < pages.size() ? Optional.of(pages.get(page)) : Optional.empty();
	}

	public boolean first() {
		return preceding(page) < 0;
	}

	/**
	 * @return whether no page that applies comes after the one it stands on, so Next leads to the preview or is Done
	 */
	public boolean last() {
		return following(page) >= pages.size();
	}

	/**
	 * @return the name of the dialog its owner wrote, for the log
	 */
	public @NotNull String name() {
		return kind.name();
	}

	/**
	 * @return the number of the page it stands on among the pages that apply, from one
	 */
	public int number() {
		return (int) pages.subList(0, Math.min(page, pages.size())).stream().filter(this::applies).count() + 1;
	}

	/**
	 * @return how many pages apply to the answers as they are
	 */
	public int count() {
		return (int) pages.stream().filter(this::applies).count();
	}

	/**
	 * @return whether the current page lets the user go on; the preview has nothing to go on to
	 */
	public boolean complete() {
		return current().map(current -> current.complete(state)).orElse(false);
	}

	public void back() {
		int before = preceding(page);
		if (before >= 0) page = before;
	}

	/**
	 * Goes on to the next page that applies, once the page is complete; a dialog that is confirmed goes on from the
	 * last page to the preview, and a hosted one stays, for Done is its owner's.
	 */
	public void next() {
		if (!complete()) return;

		int next = following(page);
		if (next < pages.size() || kind instanceof DialogKind.Confirmed<S>) page = next;
	}

	/**
	 * Moves off the page it stands on when the answers as they are now leave it out: on to the next that applies, or
	 * back to the last before it, and stays when none does.
	 */
	public void settle() {
		if (page >= pages.size() || applies(pages.get(page))) return;

		int next = following(page);
		if (next < pages.size()) {
			page = next;
			return;
		}

		int before = preceding(page);
		if (before >= 0) page = before;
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

	public void touch(@NotNull Instant now) {
		touchedAt = now;
	}
}
