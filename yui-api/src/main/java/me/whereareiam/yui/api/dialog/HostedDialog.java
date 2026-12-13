package me.whereareiam.yui.api.dialog;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * A dialog drawn on a message its owner places, such as the onboarding message or a reply that is already there, that
 * saves every answer as it is given: the same {@link DialogPage}s as a {@link Dialog}, with Back and Next, but no
 * preview, no confirm and no Cancel, since nothing waits to be confirmed. Next on the last page reads {@code Done}.
 * {@link DialogService#host} opens it.
 *
 * <pre>{@code
 * dialogs.host(message -> onboarding.show(member, message), user, new HostedDialog<Picks>() {
 *     public Picks start() { return Picks.of(saved); }
 *     public List<DialogPage<Picks>> pages() { return List.of(new ColourPage(), new SizePage()); }
 *     public CompletableFuture<Void> save(Picks picks, Fluctlight user) { return store.save(user.getId(), picks); }
 *     public CompletableFuture<Optional<MessageEditData>> done(Picks picks, Fluctlight user) { return finish(user); }
 * });
 * }</pre>
 *
 * @param <S> its state: the answers, filled page by page and saved after each
 */
public interface HostedDialog<S> {
	/**
	 * @return the state it starts from, usually the answers saved before
	 */
	@NotNull S start();

	/**
	 * @return the pages, in order
	 */
	@NotNull List<DialogPage<S>> pages();

	/**
	 * Saves the answers, after every form sent and every pick in a menu, before the page is drawn again; the page is
	 * drawn from the state as this leaves it, so it may read back what was kept and what follows from it.
	 *
	 * @param state the answers, just changed
	 * @param user  the user
	 * @return completes once they are saved, or fails with what went wrong, which the user reads above the page
	 */
	@NotNull CompletableFuture<Void> save(@NotNull S state, @NotNull Fluctlight user);

	/**
	 * The user went on from the last page, and the dialog is over.
	 *
	 * @param state the answers, all saved
	 * @param user  the user
	 * @return what the message shows afterwards, or empty to leave it to its owner, who draws over it next; failed with
	 * what went wrong, which the user reads above the last page
	 */
	@NotNull CompletableFuture<Optional<MessageEditData>> done(@NotNull S state, @NotNull Fluctlight user);
}
