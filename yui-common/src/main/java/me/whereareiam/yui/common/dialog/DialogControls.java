package me.whereareiam.yui.common.dialog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.annotation.ComponentListener;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.EntitySelectInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The buttons and the menus Yui adds to every dialog: Back, Next, Cancel, the menu and the member menu of a page, and
 * the preview's confirm button. They are the dialog's user's alone, and a click on a dialog that is over says that it
 * ended.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DialogControls {
	private final @NotNull DialogSessions sessions;
	private final @NotNull DialogView view;

	@ComponentListener(DialogView.BACK)
	public void onBack(@NotNull ButtonInteractionEvent event) {
		step(event, RunningDialog::back);
	}

	@ComponentListener(DialogView.NEXT)
	public void onNext(@NotNull ButtonInteractionEvent event) {
		step(event, RunningDialog::next);
	}

	@ComponentListener(DialogView.CHOOSE)
	public void onChoose(@NotNull StringSelectInteractionEvent event) {
		step(event, running -> choose(running, event.getValues().getFirst()));
	}

	@ComponentListener(DialogView.PICK)
	public void onPick(@NotNull EntitySelectInteractionEvent event) {
		List<Long> people = event.getMentions().getUsers().stream().map(User::getIdLong).toList();
		step(event, running -> pick(running, people));
	}

	@ComponentListener(DialogView.CANCEL)
	public void onCancel(@NotNull ButtonInteractionEvent event) {
		Optional<RunningDialog<?>> running = open(event);
		if (running.isEmpty()) return;

		sessions.end(running.get(), "was cancelled");
		event.editMessage(view.cancelled(running.get().getUser())).queue();
	}

	@ComponentListener(DialogView.CONFIRM)
	public void onConfirm(@NotNull ButtonInteractionEvent event) {
		Optional<RunningDialog<?>> running = open(event);
		if (running.isEmpty()) return;

		event.deferEdit().queue();
		confirm(event, running.get());
	}

	private <S> void confirm(ButtonInteractionEvent event, RunningDialog<S> running) {
		running.getDialog().confirm(running.getState(), running.getUser()).whenComplete((text, failure) -> {
			if (failure == null) {
				sessions.end(running, "was confirmed");
				event.getHook().editOriginal(view.done(text)).queue();
				return;
			}

			String reason = failure.getCause() != null ? failure.getCause().getMessage() : failure.getMessage();
			log.warn("[Dialogs] {} of {} could not be confirmed: {}",
					running.getDialog().getClass().getSimpleName(), running.getUser().getId(), reason);
			event.getHook().editOriginal(view.failed(running, String.valueOf(reason))).queue();
		});
	}

	private static <S> void pick(RunningDialog<S> running, List<Long> people) {
		running.current().ifPresent(page -> page.picked(running.getState(), people));
	}

	private static <S> void choose(RunningDialog<S> running, String value) {
		running.current().ifPresent(page -> page.chosen(running.getState(), value));
	}

	private void step(GenericComponentInteractionCreateEvent event, Consumer<RunningDialog<?>> change) {
		open(event).ifPresent(running -> {
			change.accept(running);
			event.editMessage(MessageEditData.fromCreateData(view.render(running))).queue();
		});
	}

	private Optional<RunningDialog<?>> open(GenericComponentInteractionCreateEvent event) {
		Optional<RunningDialog<?>> running = sessions.of(event);
		if (running.isEmpty()) event.editMessage(view.ended(event.getUser().getIdLong())).queue();

		return running;
	}
}
