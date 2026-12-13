package me.whereareiam.yui.common.dialog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.common.dialog.session.DialogKind;
import me.whereareiam.yui.common.dialog.session.DialogSessions;
import me.whereareiam.yui.common.dialog.session.RunningDialog;
import net.dv8tion.jda.api.interactions.callbacks.IMessageEditCallback;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * What follows an answer on a page, a form sent or a pick in a menu: a dialog that is confirmed is drawn again at once,
 * and a hosted one saves the answers first and is drawn from what saving left, off a page the answers now leave out;
 * when saving fails, the page stays with the failure above it. Its Done ends a hosted dialog the same way.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DialogAnswers {
	private final @NotNull DialogSessions sessions;
	private final @NotNull DialogView view;

	/**
	 * @param event   the click or the form that answered, not answered yet
	 * @param running the dialog, its page given the answer
	 */
	<S> void answered(@NotNull IMessageEditCallback event, @NotNull RunningDialog<S> running) {
		if (!(running.getKind() instanceof DialogKind.Hosted<S> hosted)) {
			event.editMessage(MessageEditData.fromCreateData(view.render(running))).queue();
			return;
		}

		event.deferEdit().queue();
		hosted.getDialog().save(running.getState(), running.getUser()).whenComplete((saved, failure) -> {
			if (failure != null) {
				event.getHook().editOriginal(view.failed(running, reason(running, "saved", failure))).queue();
				return;
			}

			running.settle();
			event.getHook().editOriginal(MessageEditData.fromCreateData(view.render(running))).queue();
		});
	}

	/**
	 * Done on a hosted dialog's last page: the dialog is over, and the message shows what its owner says, or stays for
	 * the owner to draw over.
	 *
	 * @param event   the click on Done, not answered yet
	 * @param running the dialog, on its last page
	 * @param hosted  its kind
	 */
	<S> void done(@NotNull IMessageEditCallback event, @NotNull RunningDialog<S> running, @NotNull DialogKind.Hosted<S> hosted) {
		event.deferEdit().queue();
		hosted.getDialog().done(running.getState(), running.getUser()).whenComplete((after, failure) -> {
			if (failure != null) {
				event.getHook().editOriginal(view.failed(running, reason(running, "finished", failure))).queue();
				return;
			}

			sessions.end(running, "is done");
			after.ifPresent(message -> event.getHook().editOriginal(message).queue());
		});
	}

	private static String reason(RunningDialog<?> running, String what, Throwable failure) {
		String reason = String.valueOf(failure.getCause() != null ? failure.getCause().getMessage() : failure.getMessage());
		log.warn("[Dialogs] {} of {} could not be {}: {}", running.name(), running.getUser().getId(), what, reason);

		return reason;
	}
}
