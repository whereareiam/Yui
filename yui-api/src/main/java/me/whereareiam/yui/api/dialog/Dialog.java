package me.whereareiam.yui.api.dialog;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * A short private flow that asks one user something over several pages, in a reply only they see: each page asks
 * through a form or a menu, Yui adds Back, Next and Cancel, and after the last page comes a preview with the button
 * that does what the dialog is for. Yui keeps the answers until the user confirms, cancels, or leaves the dialog for
 * longer than Discord keeps the reply (about 15 minutes); a restart ends it.
 *
 * <pre>{@code
 * dialogs.open(callback, user, new Dialog<Draft>() {
 *     public Draft start() { return new Draft(); }
 *     public List<DialogPage<Draft>> pages() { return List.of(new TextPage(), new LookPage()); }
 *     public MessageEmbed preview(Draft draft, Fluctlight user) { return draft.embed(); }
 *     public String confirmLabel(Draft draft, Fluctlight user) { return "Post"; }
 *     public CompletableFuture<String> confirm(Draft draft, Fluctlight user) { return post(draft); }
 * });
 * }</pre>
 *
 * @param <S> its state: the answers, filled page by page
 */
public interface Dialog<S> {
	/**
	 * @return a fresh state, the answers before any page; a dialog that edits something starts from it
	 */
	@NotNull S start();

	/**
	 * @return the pages, in order
	 */
	@NotNull List<DialogPage<S>> pages();

	/**
	 * @param state the answers
	 * @param user  the user
	 * @return what the preview after the last page shows
	 */
	@NotNull MessageEmbed preview(@NotNull S state, @NotNull Fluctlight user);

	/**
	 * @param state the answers
	 * @param user  the user
	 * @return the label of the button that confirms, such as {@code Post in #news}
	 */
	@NotNull String confirmLabel(@NotNull S state, @NotNull Fluctlight user);

	/**
	 * Does what the dialog is for, once the user confirmed.
	 *
	 * @param state the answers
	 * @param user  the user
	 * @return what the user reads afterwards, or failed with what went wrong
	 */
	@NotNull CompletableFuture<String> confirm(@NotNull S state, @NotNull Fluctlight user);
}
