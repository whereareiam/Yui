package me.whereareiam.yui.api.dialog;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Opens {@link Dialog}s in replies only their users see, {@link HostedDialog}s on messages their owners place, and asks
 * {@link Confirmation}s.
 */
public interface DialogService {
	/**
	 * Opens a dialog on its first page, in a reply to an interaction that only its user sees. The interaction is
	 * answered by it, so it must not be answered or deferred before.
	 *
	 * <pre>{@code
	 * @Command("embed post")
	 * public void onPost(Interaction interaction) {
	 *     dialogs.open(interaction.getReplyCallback(), interaction.getFluctlight(), new EmbedDialog(channel));
	 * }
	 * }</pre>
	 *
	 * @param interaction the command or click that opens it
	 * @param user        the user it asks, who alone may use it
	 * @param dialog      the dialog
	 * @param <S>         its state
	 */
	<S> void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Dialog<S> dialog);

	/**
	 * Asks a confirmation, in a reply to an interaction that only its user sees and only they may use. The
	 * interaction is answered by it, so it must not be answered or deferred before.
	 *
	 * <pre>{@code
	 * @Command("reload")
	 * public void onReload(Interaction interaction) {
	 *     dialogs.confirm(interaction.getReplyCallback(), interaction.getFluctlight(), confirmation(interaction.getFluctlight()));
	 * }
	 * }</pre>
	 *
	 * @param interaction  the command or click that asks it
	 * @param user         the user it asks, who alone may answer
	 * @param confirmation the confirmation
	 */
	void confirm(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Confirmation confirmation);

	/**
	 * Opens a hosted dialog on its first page, drawn where its owner places it: on a message of a channel, such as the
	 * onboarding message, or over a reply the user clicked in. Each later click draws it again on the message clicked,
	 * so it lasts as long as that message does; it ends when its user is done, when its owner ends it, and when Yui
	 * restarts.
	 *
	 * <pre>{@code
	 * @JourneyStep(journeyId = "onboarding", stepId = "badges", order = 40)
	 * public JourneyInstruction onEnter(JourneyStepContext<Object> context) {
	 *     handle = dialogs.host(message -> onboarding.show(member, message), user, new BadgesDialog(member));
	 *     return JourneyInstruction.waitForSignal();
	 * }
	 * }</pre>
	 *
	 * @param place  puts the first page where it belongs, such as by sending or editing a message; completes once it is
	 *               there
	 * @param user   the user it asks, who alone may use it
	 * @param dialog the dialog
	 * @param <S>    its state
	 * @return the dialog, for its owner to end it
	 * @throws IllegalArgumentException when none of its pages applies to the state it starts from
	 */
	<S> @NotNull DialogHandle host(
			@NotNull Function<MessageEditData, CompletableFuture<?>> place,
			@NotNull Fluctlight user,
			@NotNull HostedDialog<S> dialog
	);
}
